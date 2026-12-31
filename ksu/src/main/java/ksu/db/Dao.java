package ksu.db;

import ksu.model.Item;
import ksu.model.SeatInfo;
import ksu.model.Session;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * All business operations. The acting user is always taken from {@link Session}, and every method
 * checks the role (and ownership: lecturer-owns-unit, HoD-owns-department) before touching data.
 */
public final class Dao {
    private Dao() {}

    public static final double MAX_COURSEWORK = 40, MAX_EXAM = 60;
    private static final String TOTAL = "(r.courseWork+r.exam)";
    private static final String GRADE = "CASE WHEN " + TOTAL + ">=70 THEN 'A' WHEN " + TOTAL + ">=60 THEN 'B' WHEN "
            + TOTAL + ">=50 THEN 'C' WHEN " + TOTAL + ">=40 THEN 'D' ELSE 'E' END";

    public static String letter(double total) {
        return total >= 70 ? "A" : total >= 60 ? "B" : total >= 50 ? "C" : total >= 40 ? "D" : "E";
    }

    // ------------------------------------------------------------------ authentication
    public static Session.User login(String username, String password, String role) {
        List<Object[]> r = Db.rows("SELECT userId,username,salt,passwordHash,role,refId,fullName FROM UserAccount "
                + "WHERE username=? AND role=? AND active=TRUE", username, role);
        if (r.isEmpty()) return null;
        Object[] u = r.get(0);
        if (!Security.hash((String) u[2], password).equals(u[3])) return null;
        Session.User user = new Session.User(((Number) u[0]).intValue(), (String) u[1], (String) u[4], (String) u[5], (String) u[6]);
        audit(user.username(), "LOGIN", "Signed in as " + role);
        return user;
    }

    public static void changePassword(String oldPw, String newPw) {
        Session.User u = Session.user();
        if (u == null) throw new SecurityException("Not signed in.");
        if (newPw == null || newPw.length() < 6) throw new IllegalArgumentException("New password must be at least 6 characters.");
        Object[] row = Db.rows("SELECT salt,passwordHash FROM UserAccount WHERE userId=?", u.userId()).get(0);
        if (!Security.hash((String) row[0], oldPw).equals(row[1])) throw new IllegalArgumentException("Current password is incorrect.");
        String salt = Security.newSalt();
        Db.update("UPDATE UserAccount SET salt=?, passwordHash=? WHERE userId=?", salt, Security.hash(salt, newPw), u.userId());
        audit(u.username(), "PASSWORD_CHANGE", "Password changed");
    }

    public static void audit(String actor, String action, String details) {
        try { Db.update("INSERT INTO AuditLog(actor,action,details) VALUES (?,?,?)", actor, action, details); }
        catch (RuntimeException ignored) { }
    }

    private static String actor() { return Session.user().username(); }

    // ------------------------------------------------------------------ lookups (combo boxes)
    public static List<Item> items(String sql, Object... p) {
        List<Item> out = new ArrayList<>();
        for (Object[] r : Db.rows(sql, p)) out.add(new Item(r[0], String.valueOf(r[1])));
        return out;
    }
    public static List<Item> semesters() { return items("SELECT semesterId,name FROM Semester ORDER BY startDate"); }
    public static Item currentSemester() {
        List<Item> l = items("SELECT semesterId,name FROM Semester WHERE isCurrent=TRUE LIMIT 1");
        if (l.isEmpty()) l = items("SELECT semesterId,name FROM Semester ORDER BY startDate DESC LIMIT 1");
        return l.isEmpty() ? new Item(0, "No semester") : l.get(0);
    }

    // ------------------------------------------------------------------ STUDENT
    public static Object[] myProfile() {
        String no = Session.require("STUDENT");
        return Db.rows("SELECT studentNo,registrationNo,name,dateOfBirth,gender,nationality FROM Student WHERE studentNo=?", no).get(0);
    }

    /** Published results only. semId <= 0 means all semesters. */
    public static List<Object[]> myResults(int semId) {
        String no = Session.require("STUDENT");
        return Db.rows("SELECT cu.code, cu.name, cu.creditUnits, r.courseWork, r.exam, " + TOTAL + ", " + GRADE + ", s.name "
                + "FROM Results r JOIN CourseUnit cu ON cu.code=r.code JOIN Semester s ON s.semesterId=r.semesterId "
                + "WHERE r.studentNo=? AND r.status='PUBLISHED' AND (?=0 OR r.semesterId=?) ORDER BY s.startDate, cu.code",
                no, semId, semId);
    }

    /** Complaint candidates: published results as (code|semesterId, label). */
    public static List<Item> myComplaintTargets() {
        String no = Session.require("STUDENT");
        List<Item> out = new ArrayList<>();
        for (Object[] r : Db.rows("SELECT r.code, r.semesterId, cu.name, " + TOTAL + " FROM Results r JOIN CourseUnit cu ON cu.code=r.code "
                + "WHERE r.studentNo=? AND r.status='PUBLISHED' ORDER BY r.code", no))
            out.add(new Item(r[0] + "|" + r[1], r[0] + " - " + r[2] + " (total " + r[3] + ")"));
        return out;
    }

    public static List<Object[]> myTimetable() {
        String no = Session.require("STUDENT");
        return Db.rows("SELECT ra.eventType, cu.code, cu.name, ra.`date`, ra.startTime, ra.endTime, rm.roomName, "
                + "COALESCE(CAST(sa.seatNo AS CHAR),'Not yet allocated'), ra.allocId "
                + "FROM CourseRegistration cr JOIN RoomAllocation ra ON ra.courseUnit=cr.code AND ra.semesterId=cr.semesterId "
                + "JOIN CourseUnit cu ON cu.code=cr.code JOIN Room rm ON rm.roomId=ra.roomId "
                + "LEFT JOIN SeatAllocation sa ON sa.allocId=ra.allocId AND sa.studentNo=cr.studentNo "
                + "WHERE cr.studentNo=? AND (sa.studentNo IS NOT NULL OR NOT EXISTS ("
                + "  SELECT 1 FROM SeatAllocation s2 JOIN RoomAllocation r2 ON r2.allocId=s2.allocId "
                + "  WHERE s2.studentNo=cr.studentNo AND r2.courseUnit=ra.courseUnit AND r2.semesterId=ra.semesterId "
                + "  AND r2.eventType=ra.eventType AND r2.`date`=ra.`date`)) "
                + "ORDER BY ra.`date`, ra.startTime", no);
    }

    /** Room layout for one of the student's own sessions. Other students' seats are shown as taken, without names. */
    public static SeatInfo mySeatMap(int allocId) {
        String no = Session.require("STUDENT");
        if (Db.count("SELECT COUNT(*) FROM RoomAllocation ra JOIN CourseRegistration cr ON cr.code=ra.courseUnit AND cr.semesterId=ra.semesterId "
                + "WHERE ra.allocId=? AND cr.studentNo=?", allocId, no) == 0)
            throw new SecurityException("Access denied: you are not registered for that paper.");
        Object[] room = Db.rows("SELECT rm.roomName, rm.capacity FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId WHERE ra.allocId=?", allocId).get(0);
        Map<Integer, String> seats = new HashMap<>();
        Integer mine = null;
        for (Object[] r : Db.rows("SELECT seatNo, studentNo FROM SeatAllocation WHERE allocId=?", allocId)) {
            int seat = ((Number) r[0]).intValue();
            if (no.equals(r[1])) { mine = seat; seats.put(seat, "Your seat"); } else seats.put(seat, "Taken");
        }
        return new SeatInfo((String) room[0], ((Number) room[1]).intValue(), mine, seats);
    }

    public static void submitComplaint(String code, int semId, String message) {
        String no = Session.require("STUDENT");
        if (message == null || message.isBlank()) throw new IllegalArgumentException("Please describe your complaint.");
        if (Db.count("SELECT COUNT(*) FROM Results WHERE studentNo=? AND code=? AND semesterId=? AND status='PUBLISHED'", no, code, semId) == 0)
            throw new SecurityException("You can only complain about your own published results.");
        Object lecturer = Db.scalar("SELECT staffId FROM TeachingAssignment WHERE code=? AND semesterId=?", code, semId);
        if (lecturer == null) throw new IllegalStateException("No lecturer is assigned to " + code + " yet.");
        Db.update("INSERT INTO StudentComplaint(studentNo,code,semesterId,staffId,message) VALUES (?,?,?,?,?)",
                no, code, semId, lecturer, message.trim());
        audit(actor(), "COMPLAINT", "Complaint on " + code + " sent to " + lecturer);
    }

    public static List<Object[]> myComplaints() {
        String no = Session.require("STUDENT");
        return Db.rows("SELECT c.complaintId, c.code, st.name, c.message, c.status, c.createdAt, "
                + "COALESCE((SELECT GROUP_CONCAT(cr.message ORDER BY cr.createdAt SEPARATOR ' | ') FROM ComplaintResponse cr "
                + "WHERE cr.complaintId=c.complaintId),'Awaiting response') "
                + "FROM StudentComplaint c JOIN Staff st ON st.staffId=c.staffId WHERE c.studentNo=? ORDER BY c.createdAt DESC", no);
    }

    public static List<Object[]> myRegistrations() {
        String no = Session.require("STUDENT");
        return Db.rows("SELECT cu.code, cu.name, cu.creditUnits, sem.name, COALESCE(st.name,'Unassigned') FROM CourseRegistration cr "
                + "JOIN CourseUnit cu ON cu.code=cr.code JOIN Semester sem ON sem.semesterId=cr.semesterId "
                + "LEFT JOIN TeachingAssignment ta ON ta.code=cr.code AND ta.semesterId=cr.semesterId "
                + "LEFT JOIN Staff st ON st.staffId=ta.staffId WHERE cr.studentNo=? ORDER BY sem.startDate, cu.code", no);
    }

    // ---- admin combo-box lookups
    public static List<Item> studentItems() { admin(); return items("SELECT studentNo, CONCAT(studentNo,' - ',name) FROM Student ORDER BY studentNo"); }
    public static List<Item> staffItems() { admin(); return items("SELECT staffId, CONCAT(staffId,' - ',name) FROM Staff ORDER BY staffId"); }
    public static List<Item> deptItems() { admin(); return items("SELECT deptId, name FROM Department ORDER BY name"); }
    public static List<Item> courseItems() { admin(); return items("SELECT code, CONCAT(code,' - ',name) FROM CourseUnit ORDER BY code"); }
    public static List<Item> roomItems() { admin(); return items("SELECT roomId, CONCAT(roomName,' (cap ',capacity,')') FROM Room ORDER BY roomName"); }

    // ------------------------------------------------------------------ STAFF / LECTURER
    private static void requireTeaching(String staffId, String code, int semId) {
        if (Db.count("SELECT COUNT(*) FROM TeachingAssignment WHERE staffId=? AND code=? AND semesterId=?", staffId, code, semId) == 0)
            throw new SecurityException("Access denied: you do not teach " + code + ".");
    }

    public static List<Object[]> myUnits(int semId) {
        String id = Session.require("STAFF");
        return Db.rows("SELECT cu.code, cu.name, cu.creditUnits, "
                + "(SELECT COUNT(*) FROM CourseRegistration cr WHERE cr.code=cu.code AND cr.semesterId=ta.semesterId), "
                + "(SELECT COUNT(*) FROM Results r WHERE r.code=cu.code AND r.semesterId=ta.semesterId AND r.courseWork IS NOT NULL AND r.exam IS NOT NULL), "
                + "(SELECT COUNT(*) FROM Results r WHERE r.code=cu.code AND r.semesterId=ta.semesterId AND r.status='PUBLISHED') "
                + "FROM TeachingAssignment ta JOIN CourseUnit cu ON cu.code=ta.code WHERE ta.staffId=? AND ta.semesterId=? ORDER BY cu.code", id, semId);
    }

    public static List<Item> myUnitItems(int semId) {
        String id = Session.require("STAFF");
        return items("SELECT cu.code, CONCAT(cu.code,' - ',cu.name) FROM TeachingAssignment ta JOIN CourseUnit cu ON cu.code=ta.code "
                + "WHERE ta.staffId=? AND ta.semesterId=? ORDER BY cu.code", id, semId);
    }

    /** studentNo, name, courseWork, exam, total, grade, status for every registered student of a unit the lecturer teaches. */
    public static List<Object[]> marks(String code, int semId) {
        String id = Session.require("STAFF");
        requireTeaching(id, code, semId);
        return Db.rows("SELECT s.studentNo, s.name, r.courseWork, r.exam, " + TOTAL + ", " + GRADE + ", COALESCE(r.status,'NOT ENTERED') "
                + "FROM CourseRegistration cr JOIN Student s ON s.studentNo=cr.studentNo "
                + "LEFT JOIN Results r ON r.studentNo=cr.studentNo AND r.code=cr.code AND r.semesterId=cr.semesterId "
                + "WHERE cr.code=? AND cr.semesterId=? ORDER BY s.studentNo", code, semId);
    }

    public static void saveMark(String code, int semId, String studentNo, Double courseWork, Double exam) {
        String id = Session.require("STAFF");
        requireTeaching(id, code, semId);
        if (courseWork != null && (courseWork < 0 || courseWork > MAX_COURSEWORK))
            throw new IllegalArgumentException("Coursework must be between 0 and " + (int) MAX_COURSEWORK + " (" + studentNo + ").");
        if (exam != null && (exam < 0 || exam > MAX_EXAM))
            throw new IllegalArgumentException("Exam must be between 0 and " + (int) MAX_EXAM + " (" + studentNo + ").");
        Db.update("INSERT INTO Results(studentNo,code,semesterId,courseWork,exam,status,updatedBy) VALUES (?,?,?,?,?,'DRAFT',?) "
                + "ON DUPLICATE KEY UPDATE courseWork=VALUES(courseWork), exam=VALUES(exam), updatedBy=VALUES(updatedBy)",
                studentNo, code, semId, courseWork, exam, id);
        audit(actor(), "MARK_SAVE", code + " " + studentNo + " cw=" + courseWork + " exam=" + exam);
    }

    /** Publishes all complete results of the unit. Refuses if any registered student still has missing marks. */
    public static int publish(String code, int semId) {
        String id = Session.require("STAFF");
        requireTeaching(id, code, semId);
        int missing = Db.count("SELECT COUNT(*) FROM CourseRegistration cr LEFT JOIN Results r ON r.studentNo=cr.studentNo "
                + "AND r.code=cr.code AND r.semesterId=cr.semesterId WHERE cr.code=? AND cr.semesterId=? "
                + "AND (r.courseWork IS NULL OR r.exam IS NULL)", code, semId);
        if (missing > 0) throw new IllegalStateException(missing + " registered student(s) still have missing marks. Enter and save all marks before publishing.");
        int n = Db.update("UPDATE Results SET status='PUBLISHED', updatedBy=? WHERE code=? AND semesterId=?", id, code, semId);
        audit(actor(), "PUBLISH", "Published " + code + " results");
        return n;
    }

    public static List<Object[]> lecturerComplaints() {
        String id = Session.require("STAFF");
        return Db.rows("SELECT c.complaintId, c.studentNo, s.name, c.code, c.message, c.status, c.createdAt, "
                + "COALESCE((SELECT GROUP_CONCAT(cr.message ORDER BY cr.createdAt SEPARATOR ' | ') FROM ComplaintResponse cr "
                + "WHERE cr.complaintId=c.complaintId),'') FROM StudentComplaint c JOIN Student s ON s.studentNo=c.studentNo "
                + "WHERE c.staffId=? ORDER BY c.status, c.createdAt DESC", id);
    }

    public static void respond(int complaintId, String message) {
        String id = Session.require("STAFF");
        if (message == null || message.isBlank()) throw new IllegalArgumentException("Type a response first.");
        if (Db.count("SELECT COUNT(*) FROM StudentComplaint WHERE complaintId=? AND staffId=?", complaintId, id) == 0)
            throw new SecurityException("This complaint is not addressed to you.");
        Db.inTx(c -> {
            Db.update(c, "INSERT INTO ComplaintResponse(complaintId,staffId,message) VALUES (?,?,?)", complaintId, id, message.trim());
            Db.update(c, "UPDATE StudentComplaint SET status='RESPONDED' WHERE complaintId=?", complaintId);
            return null;
        });
        audit(actor(), "COMPLAINT_RESPONSE", "Responded to complaint #" + complaintId);
    }

    /** Test and examination timetable for the whole faculty (read-only for staff). */
    public static List<Object[]> facultyTimetable() {
        Session.User u = Session.user();
        if (u == null || !(u.role().equals("STAFF") || u.role().equals("ADMIN")))
            throw new SecurityException("Access denied.");
        return timetableRows("", new Object[0]);
    }

    private static List<Object[]> timetableRows(String where, Object[] params) {
        return Db.rows("SELECT ra.eventType, cu.code, cu.name, d.name, ra.`date`, ra.startTime, ra.endTime, rm.roomName, rm.capacity "
                + "FROM RoomAllocation ra JOIN CourseUnit cu ON cu.code=ra.courseUnit JOIN Department d ON d.deptId=cu.homeDept "
                + "JOIN Room rm ON rm.roomId=ra.roomId " + where + " ORDER BY ra.`date`, ra.startTime, rm.roomName", params);
    }

    // ------------------------------------------------------------------ HEAD OF DEPARTMENT
    /** The department this HoD heads (id, name), or null. Always derived from the Department.hod column. */
    public static Item myDept() {
        String id = Session.require("HOD");
        List<Item> l = items("SELECT deptId,name FROM Department WHERE hod=?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    private static int deptId() {
        Item d = myDept();
        if (d == null) throw new IllegalStateException("You are not assigned as Head of any department.");
        return d.intId();
    }

    public static List<Object[]> deptUnits() {
        int d = deptId();
        return Db.rows("SELECT cu.code, cu.name, cu.creditUnits, "
                + "COALESCE((SELECT GROUP_CONCAT(st.name SEPARATOR ', ') FROM TeachingAssignment ta JOIN Staff st ON st.staffId=ta.staffId "
                + "WHERE ta.code=cu.code),'Unassigned'), "
                + "(SELECT COUNT(*) FROM CourseRegistration cr WHERE cr.code=cu.code) "
                + "FROM CourseUnit cu WHERE cu.homeDept=? ORDER BY cu.code", d);
    }

    public static List<Object[]> deptTimetable() {
        return timetableRows("WHERE cu.homeDept=?", new Object[]{deptId()});
    }

    /** Room allocations for the department: room, capacity, course, session, students assigned. */
    public static List<Object[]> deptRoomAllocations() {
        int d = deptId();
        return Db.rows("SELECT rm.roomName, rm.capacity, cu.code, ra.eventType, ra.`date`, ra.startTime, ra.endTime, "
                + "(SELECT COUNT(*) FROM SeatAllocation sa WHERE sa.allocId=ra.allocId) "
                + "FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId JOIN CourseUnit cu ON cu.code=ra.courseUnit "
                + "WHERE cu.homeDept=? ORDER BY ra.`date`, ra.startTime", d);
    }

    public static List<Item> deptSessions() {
        int d = deptId();
        return items("SELECT ra.allocId, CONCAT(ra.courseUnit,' ',ra.eventType,' - ',ra.`date`,' - ',rm.roomName) "
                + "FROM RoomAllocation ra JOIN CourseUnit cu ON cu.code=ra.courseUnit JOIN Room rm ON rm.roomId=ra.roomId "
                + "WHERE cu.homeDept=? ORDER BY ra.`date`, ra.startTime, rm.roomName", d);
    }

    /** Seats of one room allocation. Rejects allocations of other departments' course units. */
    public static List<Object[]> deptSeating(int allocId) {
        int d = deptId();
        if (Db.count("SELECT COUNT(*) FROM RoomAllocation ra JOIN CourseUnit cu ON cu.code=ra.courseUnit WHERE ra.allocId=? AND cu.homeDept=?", allocId, d) == 0)
            throw new SecurityException("Access denied: that allocation belongs to another department.");
        return Db.rows("SELECT sa.seatNo, s.studentNo, s.registrationNo, s.name FROM SeatAllocation sa JOIN Student s ON s.studentNo=sa.studentNo "
                + "WHERE sa.allocId=? ORDER BY sa.seatNo", allocId);
    }

    /** Room layout with student names for one allocation of the HoD's own department. */
    public static SeatInfo deptSeatMap(int allocId) {
        int d = deptId();
        List<Object[]> room = Db.rows("SELECT rm.roomName, rm.capacity FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId "
                + "JOIN CourseUnit cu ON cu.code=ra.courseUnit WHERE ra.allocId=? AND cu.homeDept=?", allocId, d);
        if (room.isEmpty()) throw new SecurityException("Access denied: that allocation belongs to another department.");
        Map<Integer, String> seats = new HashMap<>();
        for (Object[] r : Db.rows("SELECT sa.seatNo, s.name, s.studentNo FROM SeatAllocation sa JOIN Student s ON s.studentNo=sa.studentNo WHERE sa.allocId=?", allocId))
            seats.put(((Number) r[0]).intValue(), r[1] + " (" + r[2] + ")");
        return new SeatInfo((String) room.get(0)[0], ((Number) room.get(0)[1]).intValue(), null, seats);
    }

    // ------------------------------------------------------------------ ADMINISTRATOR
    private static void admin() { Session.require("ADMIN"); }

    private static void requireText(String label, String v) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(label + " is required.");
    }

    public static void createAccount(String username, String password, String role, String refId, String fullName) {
        admin();
        requireText("Username", username); requireText("Full name", fullName);
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        String ref = (refId == null || refId.isBlank()) ? null : refId.trim();
        if (role.equals("STUDENT") && (ref == null || Db.count("SELECT COUNT(*) FROM Student WHERE studentNo=?", ref) == 0))
            throw new IllegalArgumentException("Student number not found. Register the student first.");
        if ((role.equals("STAFF") || role.equals("HOD")) && (ref == null || Db.count("SELECT COUNT(*) FROM Staff WHERE staffId=?", ref) == 0))
            throw new IllegalArgumentException("Staff ID not found. Add the staff member first.");
        String salt = Security.newSalt();
        Db.update("INSERT INTO UserAccount(username,salt,passwordHash,role,refId,fullName) VALUES (?,?,?,?,?,?)",
                username.trim(), salt, Security.hash(salt, password), role, ref, fullName.trim());
        audit(actor(), "ACCOUNT_CREATE", username + " (" + role + ")");
    }

    public static void setAccountActive(int userId, boolean active) {
        admin();
        if (userId == Session.user().userId()) throw new IllegalArgumentException("You cannot deactivate your own account.");
        Db.update("UPDATE UserAccount SET active=? WHERE userId=?", active, userId);
        audit(actor(), "ACCESS_RIGHTS", "User #" + userId + (active ? " activated" : " deactivated"));
    }

    public static void resetPassword(int userId, String newPw) {
        admin();
        if (newPw == null || newPw.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        String salt = Security.newSalt();
        Db.update("UPDATE UserAccount SET salt=?, passwordHash=? WHERE userId=?", salt, Security.hash(salt, newPw), userId);
        audit(actor(), "PASSWORD_RESET", "User #" + userId);
    }

    public static void createStudent(String no, String regNo, String name, LocalDate dob, String gender, String nationality, String password) {
        admin();
        requireText("Student number", no); requireText("Registration number", regNo); requireText("Name", name);
        requireText("Nationality", nationality);
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Initial password must be at least 6 characters.");
        Db.inTx(c -> {
            Db.update(c, "INSERT INTO Student VALUES (?,?,?,?,?,?)", no.trim(), regNo.trim(), name.trim(), dob, gender, nationality.trim());
            String salt = Security.newSalt();
            Db.update(c, "INSERT INTO UserAccount(username,salt,passwordHash,role,refId,fullName) VALUES (?,?,?,'STUDENT',?,?)",
                    no.trim(), salt, Security.hash(salt, password), no.trim(), name.trim());
            return null;
        });
        audit(actor(), "STUDENT_CREATE", no + " " + regNo);
    }

    public static void createStaff(String id, String name, String rank, LocalDate dob, String gender, int deptId, String password) {
        admin();
        requireText("Staff ID", id); requireText("Name", name); requireText("Rank", rank);
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Initial password must be at least 6 characters.");
        Db.inTx(c -> {
            Db.update(c, "INSERT INTO Staff VALUES (?,?,?,?,?,?)", id.trim(), name.trim(), rank.trim(), dob, gender, deptId);
            String salt = Security.newSalt();
            Db.update(c, "INSERT INTO UserAccount(username,salt,passwordHash,role,refId,fullName) VALUES (?,?,?,'STAFF',?,?)",
                    id.trim(), salt, Security.hash(salt, password), id.trim(), name.trim());
            return null;
        });
        audit(actor(), "STAFF_CREATE", id + " " + name);
    }

    public static void createSemester(String name, LocalDate start, LocalDate end, boolean makeCurrent) {
        admin(); requireText("Semester name", name);
        if (start == null || end == null || !end.isAfter(start)) throw new IllegalArgumentException("The end date must be after the start date.");
        Db.inTx(c -> {
            if (makeCurrent) Db.update(c, "UPDATE Semester SET isCurrent=FALSE");
            Db.update(c, "INSERT INTO Semester(name,startDate,endDate,isCurrent) VALUES (?,?,?,?)", name.trim(), start, end, makeCurrent);
            return null;
        });
        audit(actor(), "SEMESTER_CREATE", name + (makeCurrent ? " (current)" : ""));
    }

    public static void setCurrentSemester(int semId) {
        admin();
        Db.inTx(c -> {
            Db.update(c, "UPDATE Semester SET isCurrent=FALSE");
            Db.update(c, "UPDATE Semester SET isCurrent=TRUE WHERE semesterId=?", semId);
            return null;
        });
        audit(actor(), "SEMESTER_CURRENT", "Semester #" + semId + " set as current");
    }

    public static List<Object[]> listSemesters() {
        admin();
        return Db.rows("SELECT semesterId, name, startDate, endDate, IF(isCurrent,'Current','') FROM Semester ORDER BY startDate");
    }

    public static void createDepartment(String name) {
        admin(); requireText("Department name", name);
        Db.update("INSERT INTO Department(name) VALUES (?)", name.trim());
        audit(actor(), "DEPT_CREATE", name);
    }

    /** Assigns the HoD of a department (who must belong to it) and aligns the login roles. */
    public static void assignHod(int deptId, String staffId) {
        admin();
        if (Db.count("SELECT COUNT(*) FROM Staff WHERE staffId=? AND deptId=?", staffId, deptId) == 0)
            throw new IllegalArgumentException("That staff member does not belong to the selected department.");
        Db.inTx(c -> {
            Object old = Db.rows(c, "SELECT hod FROM Department WHERE deptId=?", deptId).get(0)[0];
            if (old != null) Db.update(c, "UPDATE UserAccount SET role='STAFF' WHERE refId=? AND role='HOD'", old);
            Db.update(c, "UPDATE Department SET hod=? WHERE deptId=?", staffId, deptId);
            Db.update(c, "UPDATE UserAccount SET role='HOD' WHERE refId=? AND role IN ('STAFF','HOD')", staffId);
            return null;
        });
        audit(actor(), "HOD_ASSIGN", staffId + " -> dept " + deptId);
    }

    public static void createCourseUnit(String code, String name, int credits, int deptId) {
        admin(); requireText("Course code", code); requireText("Course name", name);
        Db.update("INSERT INTO CourseUnit VALUES (?,?,?,?)", code.trim().toUpperCase(), name.trim(), credits, deptId);
        audit(actor(), "COURSE_CREATE", code + " " + name);
    }

    /** Registers a student for a unit. If the unit already has scheduled sessions, the student is seated automatically. */
    public static String registerStudent(String studentNo, String code, int semId) {
        admin();
        int[] t = Db.inTx(c -> {
            Db.update(c, "INSERT INTO CourseRegistration VALUES (?,?,?)", studentNo, code, semId);
            int assigned = 0, remaining = 0, sessions = 0;
            for (Object[] x : Db.rows(c, "SELECT DISTINCT eventType, `date` FROM RoomAllocation WHERE courseUnit=? AND semesterId=?", code, semId)) {
                int[] r = seatUnseated(c, code, semId, (String) x[0], x[1]);
                assigned += r[0]; remaining += r[1]; sessions++;
            }
            return new int[]{assigned, remaining, sessions};
        });
        audit(actor(), "REGISTRATION", studentNo + " -> " + code);
        return t[2] == 0 ? "Student registered. Seats will be allocated when a test or exam is scheduled."
                : seatingMessage("Student registered.", t);
    }

    private static String seatingMessage(String prefix, int[] r) {
        String m = prefix + " " + r[0] + " seat(s) allocated automatically.";
        if (r[1] > 0) m += " " + r[1] + " student(s) still have no seat: add another room to that session.";
        return m;
    }

    /**
     * Gives a random free seat to every registered student of a session who has none yet. Existing seats never change.
     * Returns {seated now, still unseated}.
     */
    private static int[] seatUnseated(java.sql.Connection c, String code, int semId, String type, Object date) throws SQLException {
        List<Object[]> rooms = Db.rows(c, "SELECT ra.allocId, rm.capacity FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId "
                + "WHERE ra.courseUnit=? AND ra.semesterId=? AND ra.eventType=? AND ra.`date`=? ORDER BY rm.roomId", code, semId, type, date);
        if (rooms.isEmpty()) return new int[]{0, 0};
        List<String> need = new ArrayList<>();
        for (Object[] r : Db.rows(c, "SELECT cr.studentNo FROM CourseRegistration cr WHERE cr.code=? AND cr.semesterId=? AND cr.studentNo NOT IN "
                + "(SELECT sa.studentNo FROM SeatAllocation sa JOIN RoomAllocation ra ON ra.allocId=sa.allocId "
                + "WHERE ra.courseUnit=? AND ra.semesterId=? AND ra.eventType=? AND ra.`date`=?)", code, semId, code, semId, type, date))
            need.add((String) r[0]);
        if (need.isEmpty()) return new int[]{0, 0};
        List<int[]> free = new ArrayList<>();
        for (Object[] room : rooms) {
            int allocId = ((Number) room[0]).intValue(), cap = ((Number) room[1]).intValue();
            Set<Integer> taken = new HashSet<>();
            for (Object[] t : Db.rows(c, "SELECT seatNo FROM SeatAllocation WHERE allocId=?", allocId)) taken.add(((Number) t[0]).intValue());
            for (int seat = 1; seat <= cap; seat++) if (!taken.contains(seat)) free.add(new int[]{allocId, seat});
        }
        java.security.SecureRandom rnd = new java.security.SecureRandom();
        Collections.shuffle(free, rnd);
        Collections.shuffle(need, rnd);
        int n = Math.min(free.size(), need.size());
        for (int i = 0; i < n; i++) Db.update(c, "INSERT INTO SeatAllocation VALUES (?,?,?)", free.get(i)[0], need.get(i), free.get(i)[1]);
        return new int[]{n, need.size() - n};
    }

    /** Assigns (or reassigns) the lecturer of a course unit for a semester. */
    public static void assignLecturer(String staffId, String code, int semId) {
        admin();
        Db.update("INSERT INTO TeachingAssignment(staffId,code,semesterId) VALUES (?,?,?) ON DUPLICATE KEY UPDATE staffId=VALUES(staffId)",
                staffId, code, semId);
        audit(actor(), "TEACHING_ASSIGN", staffId + " -> " + code);
    }

    public static void createRoom(String name, int capacity) {
        admin(); requireText("Room name", name);
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
        Db.update("INSERT INTO Room(roomName,capacity) VALUES (?,?)", name.trim(), capacity);
        audit(actor(), "ROOM_CREATE", name + " cap " + capacity);
    }

    /** Books a room for a test/exam and immediately seats every registered student who has no seat yet. */
    public static String createAllocation(int roomId, String code, int semId, String type, LocalDate date, LocalTime start, LocalTime end) {
        admin();
        if (date == null || start == null || end == null) throw new IllegalArgumentException("Date and times are required.");
        if (!end.isAfter(start)) throw new IllegalArgumentException("End time must be after start time.");
        if (Db.count("SELECT COUNT(*) FROM RoomAllocation WHERE roomId=? AND `date`=? AND startTime<? AND endTime>?", roomId, date, end, start) > 0)
            throw new IllegalStateException("That room is already booked during this time.");
        int[] r = Db.inTx(c -> {
            Db.update(c, "INSERT INTO RoomAllocation(roomId,courseUnit,semesterId,eventType,`date`,startTime,endTime) VALUES (?,?,?,?,?,?,?)",
                    roomId, code, semId, type, date, start, end);
            return seatUnseated(c, code, semId, type, date);
        });
        audit(actor(), "SCHEDULE", code + " " + type + " " + date);
        return seatingMessage("Scheduled.", r);
    }

    /** Distinct sessions (paper + type + date); the id is the lowest allocId of the session. */
    public static List<Item> sessions() {
        admin();
        return items("SELECT MIN(allocId), CONCAT(courseUnit,' ',eventType,' - ',`date`) FROM RoomAllocation "
                + "GROUP BY courseUnit, semesterId, eventType, `date` ORDER BY `date`, courseUnit");
    }

    /**
     * Automatic seating: every student registered for the paper gets a random seat, spread across the rooms
     * booked for that session. Replaces any earlier seating for the session.
     */
    public static String runSeating(int anyAllocId) {
        admin();
        String msg = Db.inTx(c -> {
            Object[] a = Db.rows(c, "SELECT courseUnit, semesterId, eventType, `date` FROM RoomAllocation WHERE allocId=?", anyAllocId).get(0);
            List<Object[]> rooms = Db.rows(c, "SELECT ra.allocId, rm.capacity FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId "
                    + "WHERE ra.courseUnit=? AND ra.semesterId=? AND ra.eventType=? AND ra.`date`=? ORDER BY rm.roomId", a[0], a[1], a[2], a[3]);
            List<Object[]> reg = Db.rows(c, "SELECT studentNo FROM CourseRegistration WHERE code=? AND semesterId=?", a[0], a[1]);
            int capacity = 0;
            for (Object[] r : rooms) capacity += ((Number) r[1]).intValue();
            if (reg.isEmpty()) throw new IllegalStateException("No students are registered for " + a[0] + ".");
            if (capacity < reg.size())
                throw new IllegalStateException("Rooms hold " + capacity + " but " + reg.size() + " students are registered. Add another room to this session.");
            List<String> students = new ArrayList<>();
            for (Object[] r : reg) students.add((String) r[0]);
            Collections.shuffle(students, new java.security.SecureRandom());
            for (Object[] r : rooms) Db.update(c, "DELETE FROM SeatAllocation WHERE allocId=?", r[0]);
            int idx = 0;
            for (Object[] r : rooms) {
                int cap = ((Number) r[1]).intValue();
                for (int seat = 1; seat <= cap && idx < students.size(); seat++)
                    Db.update(c, "INSERT INTO SeatAllocation VALUES (?,?,?)", r[0], students.get(idx++), seat);
            }
            return students.size() + " students seated for " + a[0] + " " + a[2] + " across " + rooms.size() + " room(s).";
        });
        audit(actor(), "SEATING", msg);
        return msg;
    }

    // ---- admin listings
    public static List<Object[]> listAccounts() {
        admin();
        return Db.rows("SELECT userId, username, fullName, role, COALESCE(refId,'-'), IF(active,'Active','Disabled') FROM UserAccount ORDER BY role, username");
    }
    public static List<Object[]> listStudents() {
        admin();
        return Db.rows("SELECT studentNo, registrationNo, name, dateOfBirth, gender, nationality FROM Student ORDER BY studentNo");
    }
    public static List<Object[]> listStaff() {
        admin();
        return Db.rows("SELECT s.staffId, s.name, s.`rank`, d.name, s.gender FROM Staff s JOIN Department d ON d.deptId=s.deptId ORDER BY s.staffId");
    }
    public static List<Object[]> listDepartments() {
        admin();
        return Db.rows("SELECT d.deptId, d.name, COALESCE(s.name,'Not assigned') FROM Department d LEFT JOIN Staff s ON s.staffId=d.hod ORDER BY d.deptId");
    }
    public static List<Object[]> listCourseUnits() {
        admin();
        return Db.rows("SELECT cu.code, cu.name, cu.creditUnits, d.name, COALESCE((SELECT GROUP_CONCAT(st.name SEPARATOR ', ') "
                + "FROM TeachingAssignment ta JOIN Staff st ON st.staffId=ta.staffId WHERE ta.code=cu.code),'Unassigned') "
                + "FROM CourseUnit cu JOIN Department d ON d.deptId=cu.homeDept ORDER BY cu.code");
    }
    public static List<Object[]> listRegistrations() {
        admin();
        return Db.rows("SELECT cr.studentNo, s.name, cr.code, cu.name, sem.name FROM CourseRegistration cr JOIN Student s ON s.studentNo=cr.studentNo "
                + "JOIN CourseUnit cu ON cu.code=cr.code JOIN Semester sem ON sem.semesterId=cr.semesterId ORDER BY cr.studentNo, cr.code");
    }
    public static List<Object[]> listRooms() {
        admin();
        return Db.rows("SELECT roomId, roomName, capacity FROM Room ORDER BY roomId");
    }
    public static List<Object[]> listSchedule() {
        admin();
        return Db.rows("SELECT ra.allocId, ra.eventType, ra.courseUnit, ra.`date`, ra.startTime, ra.endTime, rm.roomName, "
                + "(SELECT COUNT(*) FROM SeatAllocation sa WHERE sa.allocId=ra.allocId), rm.capacity "
                + "FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId ORDER BY ra.`date`, ra.startTime");
    }
    public static List<Object[]> auditLog() {
        admin();
        return Db.rows("SELECT logId, actor, action, details, createdAt FROM AuditLog ORDER BY logId DESC LIMIT 200");
    }

    // ------------------------------------------------------------------ seat arrangement views
    private static SeatInfo seatInfoNamed(int allocId) {
        Object[] room = Db.rows("SELECT rm.roomName, rm.capacity FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId WHERE ra.allocId=?", allocId).get(0);
        Map<Integer, String> seats = new HashMap<>();
        for (Object[] r : Db.rows("SELECT sa.seatNo, s.name, s.studentNo FROM SeatAllocation sa JOIN Student s ON s.studentNo=sa.studentNo WHERE sa.allocId=?", allocId))
            seats.put(((Number) r[0]).intValue(), r[1] + " (" + r[2] + ")");
        return new SeatInfo((String) room[0], ((Number) room[1]).intValue(), null, seats);
    }

    private static List<Object[]> seatRows(int allocId) {
        return Db.rows("SELECT sa.seatNo, s.studentNo, s.registrationNo, s.name FROM SeatAllocation sa JOIN Student s ON s.studentNo=sa.studentNo "
                + "WHERE sa.allocId=? ORDER BY sa.seatNo", allocId);
    }

    private static final String SESSION_LABEL = "CONCAT(ra.courseUnit,' ',ra.eventType,' - ',ra.`date`,' - ',rm.roomName)";

    public static List<Item> staffSemesters() {
        String id = Session.require("STAFF");
        return items("SELECT s.semesterId, s.name FROM TeachingAssignment ta JOIN Semester s ON s.semesterId=ta.semesterId "
                + "WHERE ta.staffId=? GROUP BY s.semesterId, s.name, s.startDate ORDER BY s.startDate", id);
    }

    /** The current semester if the lecturer teaches in it, otherwise the latest semester they teach in. */
    public static int defaultStaffSemester() {
        String id = Session.require("STAFF");
        Item cur = currentSemester();
        if (Db.count("SELECT COUNT(*) FROM TeachingAssignment WHERE staffId=? AND semesterId=?", id, cur.intId()) > 0) return cur.intId();
        List<Item> mine = staffSemesters();
        return mine.isEmpty() ? cur.intId() : mine.get(mine.size() - 1).intId();
    }

    private static void requireStaffAlloc(int allocId) {
        String id = Session.require("STAFF");
        if (Db.count("SELECT COUNT(*) FROM RoomAllocation ra JOIN TeachingAssignment ta ON ta.code=ra.courseUnit AND ta.semesterId=ra.semesterId "
                + "WHERE ra.allocId=? AND ta.staffId=?", allocId, id) == 0)
            throw new SecurityException("Access denied: you do not teach that paper.");
    }

    public static List<Item> staffSessions(int semId) {
        String id = Session.require("STAFF");
        return items("SELECT ra.allocId, " + SESSION_LABEL + " FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId "
                + "JOIN TeachingAssignment ta ON ta.code=ra.courseUnit AND ta.semesterId=ra.semesterId "
                + "WHERE ta.staffId=? AND ra.semesterId=? ORDER BY ra.`date`, ra.startTime, rm.roomName", id, semId);
    }
    public static SeatInfo staffSeatMap(int allocId) { requireStaffAlloc(allocId); return seatInfoNamed(allocId); }
    public static List<Object[]> staffSeating(int allocId) { requireStaffAlloc(allocId); return seatRows(allocId); }

    public static List<Item> adminSessionRooms() {
        admin();
        return items("SELECT ra.allocId, " + SESSION_LABEL + " FROM RoomAllocation ra JOIN Room rm ON rm.roomId=ra.roomId ORDER BY ra.`date`, ra.startTime, rm.roomName");
    }
    public static SeatInfo adminSeatMap(int allocId) { admin(); return seatInfoNamed(allocId); }
    public static List<Object[]> adminSeating(int allocId) { admin(); return seatRows(allocId); }

    // ------------------------------------------------------------------ sidebar helpers
    /** (date, label) of every scheduled session visible to the signed-in user. */
    public static List<Object[]> upcoming() {
        Session.User u = Session.user();
        String base = "SELECT DISTINCT ra.`date`, CONCAT(ra.courseUnit,' ',ra.eventType) FROM RoomAllocation ra ";
        switch (u.role()) {
            case "STUDENT":
                return Db.rows(base + "JOIN CourseRegistration cr ON cr.code=ra.courseUnit AND cr.semesterId=ra.semesterId WHERE cr.studentNo=? ORDER BY ra.`date`", u.refId());
            case "HOD":
                Item d = myDept();
                if (d == null) return new ArrayList<>();
                return Db.rows(base + "JOIN CourseUnit cu ON cu.code=ra.courseUnit WHERE cu.homeDept=? ORDER BY ra.`date`", d.intId());
            default:
                return Db.rows(base + "ORDER BY ra.`date`");
        }
    }

    public static int pendingComplaints() {
        return Db.count("SELECT COUNT(*) FROM StudentComplaint WHERE staffId=? AND status='PENDING'", Session.require("STAFF"));
    }

    /** Overview counts for the administrator dashboard. */
    public static Map<String, Integer> adminCounts() {
        admin();
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("Students", Db.count("SELECT COUNT(*) FROM Student"));
        m.put("Staff", Db.count("SELECT COUNT(*) FROM Staff"));
        m.put("Departments", Db.count("SELECT COUNT(*) FROM Department"));
        m.put("Course units", Db.count("SELECT COUNT(*) FROM CourseUnit"));
        m.put("Registrations", Db.count("SELECT COUNT(*) FROM CourseRegistration"));
        m.put("Rooms", Db.count("SELECT COUNT(*) FROM Room"));
        m.put("Scheduled room bookings", Db.count("SELECT COUNT(*) FROM RoomAllocation"));
        m.put("Seats allocated", Db.count("SELECT COUNT(*) FROM SeatAllocation"));
        m.put("Published results", Db.count("SELECT COUNT(*) FROM Results WHERE status='PUBLISHED'"));
        m.put("Open complaints", Db.count("SELECT COUNT(*) FROM StudentComplaint WHERE status='PENDING'"));
        return m;
    }
}
