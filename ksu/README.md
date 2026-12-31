# Kisii State University: Results Management System (Java Swing + MySQL)

Database-driven desktop application with four role-based portals: **Student, Staff/Lecturer, Head of Department, System Administrator**.

## 1. Set up the permanent MySQL database
1. Install MySQL 8 (or XAMPP/MariaDB 10.5+) and make sure it is running.
2. Run `db/schema.sql` once (MySQL Workbench / phpMyAdmin: open the file and run it; or `mysql -u root -p < db/schema.sql`).
   It creates the `ksu_results` database and all tables, plus one login: **admin / admin123** (change the password after signing in).
   It is safe to run again at any time: it never deletes data.
3. *Optional:* run `db/demo-data.sql` once on an empty database to load the fictional sample students, staff, results and seats.
4. If your MySQL user/password differ from root/empty, edit `src/main/resources/db.properties`.

Everything done in the app (accounts, students, staff, semesters, departments, course units, registrations, rooms, schedules, seating, marks, complaints, password changes) is saved in MySQL and is still there the next time you open the program.
`db/reset.sql` is the only script that deletes data. Use it only when you want to start again from nothing.

### Starting with an empty database (real use)
Sign in as **admin** and set things up in this order: Academics tab (create the semester, departments, course units) → People (staff, then students) → Academics (assign Heads of Department and lecturers) → Registration → Rooms & Exams. Then lecturers can enter marks.

## 2. Run in IntelliJ IDEA
1. **File > Open** and choose this folder's `pom.xml`, then "Open as Project". IntelliJ downloads the MySQL driver through Maven.
2. Use JDK 17 or newer (File > Project Structure > SDK).
3. Open `src/main/java/ksu/Main.java` and press Run.

## Demo logins (fictional data)
| Role | Username | Password |
|---|---|---|
| Student | ST001 ... ST006 | student123 |
| Staff / Lecturer | STF001 (James Otieno), STF002 (Mary Wanjiku), STF004 (Grace Achieng), STF006 (Kevin Omondi) | staff123 |
| Head of Department | STF003 (Computer Science), STF005 (Business Studies), STF007 (Electrical Engineering) | hod123 |
| Administrator | admin | admin123 (also the default login on an empty database) |

These student, staff and HoD accounts exist only if you loaded `db/demo-data.sql`. The login screen shows the demo password for the selected role. Set `SHOW_DEMO_HINT = false` in `LoginPanel.java` before real use.

## What each role can do
- **Student:** own published results, own test/exam timetable with room and seat (click a timetable row to see the room map with your seat in red), submit complaints to the lecturer of that unit, track the response.
- **Staff:** only their assigned units; enter/edit coursework (/40) and exam (/60) in a grid (click a yellow cell and type); publish; answer complaints; faculty timetable; **Seating tab** with the room map and the name of every student in the rooms of their papers.
- **HoD:** only their own department: course units, timetable, room allocations, seating plans (room map plus seat list).
- **Administrator:** accounts and access rights, students, staff, departments, HoD assignment, course units, registrations, teaching assignments, rooms, schedules, **Seating Plan tab** (every room map), audit log. Does not edit marks.

## Seating is automatic
- Scheduling a test/exam in a room seats every registered student at random straight away.
- Registering a student for a unit that already has a scheduled session seats that student in a free seat. Seats already given never change.
- Adding a second room to a session seats the students who did not fit. A message tells the administrator if there are still not enough seats.
- *Re-shuffle seats* (Rooms & Exams) deliberately re-draws a whole session.
- Every role sees the arrangement: students see their own seat in red, lecturers/HoD/administrator see the whole room with student names.

## If a lecturer sees no course units or no students
A lecturer's Marks Entry is filled by the administrator: Academics > *Assign lecturer to course unit* (for that semester), then Registration > register the students for the unit. The Marks Entry page explains this when it is empty, and has a Semester list in case the lecturer teaches in a semester other than the current one.

## Try these to see the rules working
- Log in as **STF002**, open Marks Entry > CSC103: two students have no marks, so *Publish* is refused until all are entered.
- Log in as **ST004**: CSC102 total is 63; send a complaint, then log in as **STF001** and answer it.
- Log in as **admin** > Rooms & Exams > pick *EEE101 EXAM* > *Run automatic seating*; then check **ST006**'s timetable.
- Log in as **STF003**: only Computer Science data is visible. Lecturers can never open another lecturer's unit; every Dao method re-checks the signed-in user.

## Design notes
- Tables from the assignment are kept (Department, Staff, Student, CourseUnit, Results, Room, RoomAllocation) and extended with: Semester, UserAccount, CourseRegistration, TeachingAssignment, SeatAllocation, StudentComplaint, ComplaintResponse, AuditLog.
- `RoomAllocation` is also the test/exam schedule (type TEST/EXAM, start and end time, semester). A large paper uses one row per room; seating spreads students across them.
- `Results` has a semester, a DRAFT/PUBLISHED status, and a foreign key to `CourseRegistration`, so a result can only exist for a registered student. Check constraints keep coursework 0-40 and exam 0-60.
- Passwords are stored as salted SHA-256 hashes. All SQL is parameterised.
- Placeholder contact details (email/phone) are in `LandingPanel.contactSection()`.

## Credits
Icons: [Lucide](https://lucide.dev) (ISC licence, see LICENSE-lucide.txt) and [Simple Icons](https://simpleicons.org) (CC0). Fonts: Montserrat and Lexend (SIL Open Font License).
