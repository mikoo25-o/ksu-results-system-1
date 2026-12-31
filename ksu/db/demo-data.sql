-- OPTIONAL fictional demo data (students ST001-ST006, staff STF001-STF007, units, results, rooms, seats, complaints).
-- Run db/schema.sql first, then run this ONCE on an empty database. Do not run it on a database holding real records.
USE ksu_results;
INSERT INTO Semester(name,startDate,endDate,isCurrent) VALUES
 ('2025/2026 Semester 1', DATE_SUB(CURDATE(), INTERVAL 70 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), TRUE),
 ('2025/2026 Semester 2', DATE_ADD(CURDATE(), INTERVAL 60 DAY), DATE_ADD(CURDATE(), INTERVAL 160 DAY), FALSE);
INSERT INTO Department(name) VALUES ('Computer Science'),('Business Studies'),('Electrical Engineering');
INSERT INTO Staff VALUES
 ('STF001','James Otieno','Lecturer','1982-03-14','M',1),
 ('STF002','Mary Wanjiku','Lecturer','1985-07-02','F',1),
 ('STF003','Peter Mwangi','Head of Department','1975-11-20','M',1),
 ('STF004','Grace Achieng','Lecturer','1988-01-09','F',2),
 ('STF005','Samuel Ochieng','Head of Department','1972-05-30','M',2),
 ('STF006','Kevin Omondi','Lecturer','1990-09-17','M',3),
 ('STF007','Daniel Kiprop','Head of Department','1970-12-04','M',3);
UPDATE Department SET hod='STF003' WHERE deptId=1;
UPDATE Department SET hod='STF005' WHERE deptId=2;
UPDATE Department SET hod='STF007' WHERE deptId=3;
INSERT INTO Student VALUES
 ('ST001','KSU/CS/001/2025','Achieng Atieno','2005-02-11','F','Kenyan'),
 ('ST002','KSU/CS/002/2025','Brian Nyakundi','2004-08-23','M','Kenyan'),
 ('ST003','KSU/CS/003/2025','Cynthia Moraa','2005-05-06','F','Kenyan'),
 ('ST004','KSU/CS/004/2025','Dennis Onsongo','2004-12-19','M','Kenyan'),
 ('ST005','KSU/BUS/001/2025','Esther Kerubo','2005-03-28','F','Kenyan'),
 ('ST006','KSU/EE/001/2025','Felix Mogaka','2004-10-02','M','Kenyan');
INSERT INTO CourseUnit VALUES
 ('CSC101','Programming I',3,1),('CSC102','Database Systems',3,1),('CSC103','Computer Networks',3,1),
 ('BUS101','Principles of Management',3,2),('BUS102','Financial Accounting',3,2),
 ('EEE101','Circuit Theory',4,3);
INSERT IGNORE INTO UserAccount(username,salt,passwordHash,role,refId,fullName) VALUES
('admin','salt-admin','5e6cce97da51f50e0c633f07fdf4c7e77a14a9379f17f42afdcc21a0aed27795','ADMIN',NULL,'System Administrator'),
('ST001','salt-ST001','b6a1fbd00baa73e885cae3a29aaf802159e6d7f54070b9a7d5db39772f54f12b','STUDENT','ST001','Achieng Atieno'),
('ST002','salt-ST002','7fd6bb54af8fc5b933ec5da77f34256820970aca6cbf98113fe7a7f370678699','STUDENT','ST002','Brian Nyakundi'),
('ST003','salt-ST003','693bf04edae659aaa09ed72bd14b6b892c301606cd3a426fe32910c14031cd3c','STUDENT','ST003','Cynthia Moraa'),
('ST004','salt-ST004','53757e47f505aa95cfebd0b8fb0f88ce03e32d9ddce22d5b8cdd6bdefbb29a18','STUDENT','ST004','Dennis Onsongo'),
('ST005','salt-ST005','9ee17a2688393009bf9aa6ad5e9704b6f092ceba802db4a178679932f4f29f72','STUDENT','ST005','Esther Kerubo'),
('ST006','salt-ST006','3f7c81a5084ba018d7eb462cca69ff559a57aaa59e4d5651dd45d03d475b42e2','STUDENT','ST006','Felix Mogaka'),
('STF001','salt-STF001','a1db59bf33f186a6557d648907e0a2e7d97cc9468ca87668da88cde3fb48c70b','STAFF','STF001','James Otieno'),
('STF002','salt-STF002','f3b7d893c87e22aa94fb978b0d449132a8255488790c81b6144db4e9308d8cb1','STAFF','STF002','Mary Wanjiku'),
('STF003','salt-STF003','06cc640b221ad18211647ff74e672826f431e42c0af016ea303b3cd2171e7eb5','HOD','STF003','Peter Mwangi'),
('STF004','salt-STF004','396add7a2597c49d45050b9e24bfa4be361462311f84183e5aff9458ed88ff48','STAFF','STF004','Grace Achieng'),
('STF005','salt-STF005','43ace32d34f0c7d6354c770a49f2ef0f8e4866791b84375c8adf1f3d3d022448','HOD','STF005','Samuel Ochieng'),
('STF006','salt-STF006','e91d55618ffa53cb4c233e04a74e8d8697c8e77f8ec3dd213d20979a8b92857b','STAFF','STF006','Kevin Omondi'),
('STF007','salt-STF007','ddcd7cb3c373883a2bf53136d453503878e6fce17e925b0eac6c62e9060e1aa5','HOD','STF007','Daniel Kiprop');
INSERT INTO TeachingAssignment VALUES
 ('STF001','CSC101',1),('STF001','CSC102',1),('STF002','CSC103',1),
 ('STF004','BUS101',1),('STF004','BUS102',1),('STF006','EEE101',1);
INSERT INTO CourseRegistration VALUES
 ('ST001','CSC101',1),('ST002','CSC101',1),('ST003','CSC101',1),('ST004','CSC101',1),
 ('ST001','CSC102',1),('ST002','CSC102',1),('ST003','CSC102',1),('ST004','CSC102',1),
 ('ST001','CSC103',1),('ST002','CSC103',1),('ST003','CSC103',1),('ST004','CSC103',1),
 ('ST005','BUS101',1),('ST005','BUS102',1),('ST006','EEE101',1);
INSERT INTO Results(studentNo,code,semesterId,courseWork,exam,status,updatedBy) VALUES
 ('ST001','CSC101',1,25,50,'PUBLISHED','STF001'),('ST002','CSC101',1,22,45,'PUBLISHED','STF001'),
 ('ST003','CSC101',1,28,52,'PUBLISHED','STF001'),('ST004','CSC101',1,20,38,'PUBLISHED','STF001'),
 ('ST001','CSC102',1,28,55,'PUBLISHED','STF001'),('ST002','CSC102',1,24,48,'PUBLISHED','STF001'),
 ('ST003','CSC102',1,30,58,'PUBLISHED','STF001'),('ST004','CSC102',1,21,42,'PUBLISHED','STF001'),
 ('ST001','CSC103',1,26,50,'DRAFT','STF002'),('ST002','CSC103',1,23,41,'DRAFT','STF002'),
 ('ST005','BUS101',1,31,52,'PUBLISHED','STF004'),('ST005','BUS102',1,27,40,'DRAFT','STF004'),
 ('ST006','EEE101',1,33,55,'PUBLISHED','STF006');
INSERT INTO Room(roomName,capacity) VALUES
 ('Lecture Hall 1',40),('Computer Lab 1',2),('Computer Lab 2',3),('Business Hall',30),('Engineering Room 1',20);
INSERT INTO RoomAllocation(roomId,courseUnit,semesterId,eventType,`date`,startTime,endTime) VALUES
 (1,'CSC101',1,'TEST',DATE_ADD(CURDATE(),INTERVAL 3 DAY),'09:00','11:00'),
 (2,'CSC102',1,'EXAM',DATE_ADD(CURDATE(),INTERVAL 8 DAY),'09:00','12:00'),
 (3,'CSC102',1,'EXAM',DATE_ADD(CURDATE(),INTERVAL 8 DAY),'09:00','12:00'),
 (1,'CSC103',1,'EXAM',DATE_ADD(CURDATE(),INTERVAL 10 DAY),'14:00','17:00'),
 (4,'BUS101',1,'EXAM',DATE_ADD(CURDATE(),INTERVAL 9 DAY),'09:00','12:00'),
 (4,'BUS102',1,'TEST',DATE_ADD(CURDATE(),INTERVAL 4 DAY),'10:00','12:00'),
 (5,'EEE101',1,'EXAM',DATE_ADD(CURDATE(),INTERVAL 11 DAY),'09:00','12:00');
-- Seats for every session except EEE101 (left for the administrator to run automatic seating).
INSERT INTO SeatAllocation VALUES
 (1,'ST002',1),(1,'ST004',2),(1,'ST001',3),(1,'ST003',4),
 (2,'ST003',1),(2,'ST001',2),
 (3,'ST004',1),(3,'ST002',2),
 (4,'ST004',1),(4,'ST001',2),(4,'ST003',3),(4,'ST002',4),
 (5,'ST005',1),(6,'ST005',1);
INSERT INTO StudentComplaint(studentNo,code,semesterId,staffId,message,status) VALUES
 ('ST004','CSC102',1,'STF001','Please recheck my exam script; I think question 4 was not marked.','PENDING'),
 ('ST002','CSC101',1,'STF001','My coursework mark seems lower than the assignments I submitted.','RESPONDED');
INSERT INTO ComplaintResponse(complaintId,staffId,message) VALUES
 (2,'STF001','I rechecked your records. One assignment was missing, and the mark has been corrected.');
INSERT INTO AuditLog(actor,action,details) VALUES ('system','SEED','Demo data loaded');
