-- Kisii State University Results System: PERMANENT schema.
-- Safe to run any number of times: it never drops tables or deletes data.
-- Run:  mysql -u root -p < db/schema.sql      (or open it in MySQL Workbench / phpMyAdmin and run it)
-- Afterwards sign in as  admin / admin123  and change the password. Optional sample data: db/demo-data.sql
CREATE DATABASE IF NOT EXISTS ksu_results CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ksu_results;

CREATE TABLE IF NOT EXISTS Semester (
  semesterId INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(60) NOT NULL UNIQUE,
  startDate DATE NOT NULL,
  endDate DATE NOT NULL,
  isCurrent BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS Department (
  deptId INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE,
  hod VARCHAR(10) NULL
);
CREATE TABLE IF NOT EXISTS Staff (
  staffId VARCHAR(10) PRIMARY KEY,
  name VARCHAR(80) NOT NULL,
  `rank` VARCHAR(40) NOT NULL,
  dateOfBirth DATE NOT NULL,
  gender ENUM('M','F') NOT NULL,
  deptId INT NOT NULL,
  FOREIGN KEY (deptId) REFERENCES Department(deptId)
);
-- Department.hod and Staff.deptId reference each other, so this key is added after both tables exist (only once).
SET @fk := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
            WHERE CONSTRAINT_SCHEMA = 'ksu_results' AND TABLE_NAME = 'Department' AND CONSTRAINT_NAME = 'fk_dept_hod');
SET @sql := IF(@fk = 0, 'ALTER TABLE Department ADD CONSTRAINT fk_dept_hod FOREIGN KEY (hod) REFERENCES Staff(staffId)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
CREATE TABLE IF NOT EXISTS Student (
  studentNo VARCHAR(10) PRIMARY KEY,
  registrationNo VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(80) NOT NULL,
  dateOfBirth DATE NOT NULL,
  gender ENUM('M','F') NOT NULL,
  nationality VARCHAR(40) NOT NULL
);
CREATE TABLE IF NOT EXISTS CourseUnit (
  code VARCHAR(10) PRIMARY KEY,
  name VARCHAR(80) NOT NULL,
  creditUnits INT NOT NULL CHECK (creditUnits BETWEEN 1 AND 12),
  homeDept INT NOT NULL,
  FOREIGN KEY (homeDept) REFERENCES Department(deptId)
);
CREATE TABLE IF NOT EXISTS UserAccount (
  userId INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(30) NOT NULL UNIQUE,
  salt VARCHAR(40) NOT NULL,
  passwordHash CHAR(64) NOT NULL,
  role ENUM('ADMIN','STUDENT','STAFF','HOD') NOT NULL,
  refId VARCHAR(10) NULL,
  fullName VARCHAR(80) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS CourseRegistration (
  studentNo VARCHAR(10) NOT NULL,
  code VARCHAR(10) NOT NULL,
  semesterId INT NOT NULL,
  PRIMARY KEY (studentNo, code, semesterId),
  FOREIGN KEY (studentNo) REFERENCES Student(studentNo),
  FOREIGN KEY (code) REFERENCES CourseUnit(code),
  FOREIGN KEY (semesterId) REFERENCES Semester(semesterId)
);
CREATE TABLE IF NOT EXISTS TeachingAssignment (
  staffId VARCHAR(10) NOT NULL,
  code VARCHAR(10) NOT NULL,
  semesterId INT NOT NULL,
  PRIMARY KEY (staffId, code, semesterId),
  UNIQUE KEY one_lecturer_per_unit (code, semesterId),
  FOREIGN KEY (staffId) REFERENCES Staff(staffId),
  FOREIGN KEY (code) REFERENCES CourseUnit(code),
  FOREIGN KEY (semesterId) REFERENCES Semester(semesterId)
);
-- Results only exist for students registered for the unit (composite FK).
CREATE TABLE IF NOT EXISTS Results (
  studentNo VARCHAR(10) NOT NULL,
  code VARCHAR(10) NOT NULL,
  semesterId INT NOT NULL,
  courseWork DECIMAL(5,2) NULL CHECK (courseWork BETWEEN 0 AND 40),
  exam DECIMAL(5,2) NULL CHECK (exam BETWEEN 0 AND 60),
  status ENUM('DRAFT','PUBLISHED') NOT NULL DEFAULT 'DRAFT',
  updatedBy VARCHAR(10) NULL,
  updatedAt TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (studentNo, code, semesterId),
  FOREIGN KEY (studentNo, code, semesterId) REFERENCES CourseRegistration(studentNo, code, semesterId)
);
CREATE TABLE IF NOT EXISTS Room (
  roomId INT AUTO_INCREMENT PRIMARY KEY,
  roomName VARCHAR(60) NOT NULL UNIQUE,
  capacity INT NOT NULL CHECK (capacity > 0)
);
-- RoomAllocation doubles as the test/exam schedule (one row per room used by a paper).
CREATE TABLE IF NOT EXISTS RoomAllocation (
  allocId INT AUTO_INCREMENT PRIMARY KEY,
  roomId INT NOT NULL,
  courseUnit VARCHAR(10) NOT NULL,
  semesterId INT NOT NULL,
  eventType ENUM('TEST','EXAM') NOT NULL,
  `date` DATE NOT NULL,
  startTime TIME NOT NULL,
  endTime TIME NOT NULL,
  FOREIGN KEY (roomId) REFERENCES Room(roomId),
  FOREIGN KEY (courseUnit) REFERENCES CourseUnit(code),
  FOREIGN KEY (semesterId) REFERENCES Semester(semesterId)
);
CREATE TABLE IF NOT EXISTS SeatAllocation (
  allocId INT NOT NULL,
  studentNo VARCHAR(10) NOT NULL,
  seatNo INT NOT NULL,
  PRIMARY KEY (allocId, studentNo),
  UNIQUE KEY one_student_per_seat (allocId, seatNo),
  FOREIGN KEY (allocId) REFERENCES RoomAllocation(allocId) ON DELETE CASCADE,
  FOREIGN KEY (studentNo) REFERENCES Student(studentNo)
);
CREATE TABLE IF NOT EXISTS StudentComplaint (
  complaintId INT AUTO_INCREMENT PRIMARY KEY,
  studentNo VARCHAR(10) NOT NULL,
  code VARCHAR(10) NOT NULL,
  semesterId INT NOT NULL,
  staffId VARCHAR(10) NOT NULL,
  message TEXT NOT NULL,
  status ENUM('PENDING','RESPONDED') NOT NULL DEFAULT 'PENDING',
  createdAt TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (studentNo, code, semesterId) REFERENCES CourseRegistration(studentNo, code, semesterId),
  FOREIGN KEY (staffId) REFERENCES Staff(staffId)
);
CREATE TABLE IF NOT EXISTS ComplaintResponse (
  responseId INT AUTO_INCREMENT PRIMARY KEY,
  complaintId INT NOT NULL,
  staffId VARCHAR(10) NOT NULL,
  message TEXT NOT NULL,
  createdAt TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (complaintId) REFERENCES StudentComplaint(complaintId),
  FOREIGN KEY (staffId) REFERENCES Staff(staffId)
);
CREATE TABLE IF NOT EXISTS AuditLog (
  logId INT AUTO_INCREMENT PRIMARY KEY,
  actor VARCHAR(30) NOT NULL,
  action VARCHAR(40) NOT NULL,
  details VARCHAR(255) NOT NULL,
  createdAt TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Default administrator (created only if it does not exist yet).
INSERT IGNORE INTO UserAccount(username,salt,passwordHash,role,refId,fullName)
VALUES ('admin','salt-admin','5e6cce97da51f50e0c633f07fdf4c7e77a14a9379f17f42afdcc21a0aed27795','ADMIN',NULL,'System Administrator');
