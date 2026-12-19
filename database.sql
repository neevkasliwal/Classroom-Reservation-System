-- =====================================================================
-- Classroom Reservation System Database Schema & Initial Data
-- BMS College of Engineering - Department of Computer Science & Engg.
-- Classrooms: C-206, C-207, C-208, C-209, C-210
-- =====================================================================

CREATE DATABASE IF NOT EXISTS classroom_reservation_system
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE classroom_reservation_system;

-- Drop tables in reverse FK dependency order if re-initializing
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS timetable;
DROP TABLE IF EXISTS classrooms;
DROP TABLE IF EXISTS users;

-- ---------------------------------------------------------------------
-- Table 1: users
-- Stores teacher and class representative (CR) accounts.
-- Passwords are stored as PBKDF2WithHmacSHA256 salted hashes.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id       INT          NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('TEACHER', 'CR') NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table 2: classrooms
-- Stores the five college classrooms.
-- ---------------------------------------------------------------------
CREATE TABLE classrooms (
    classroom_id   INT         NOT NULL AUTO_INCREMENT,
    classroom_name VARCHAR(30) NOT NULL,
    capacity       INT         DEFAULT 60,
    PRIMARY KEY (classroom_id),
    UNIQUE KEY uq_classrooms_name (classroom_name)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table 3: timetable
-- Stores recurring weekly schedules for each classroom.
-- Cancelled classes remain in the table with status = 'CANCELLED'.
-- ---------------------------------------------------------------------
CREATE TABLE timetable (
    timetable_id  INT          NOT NULL AUTO_INCREMENT,
    classroom_id  INT          NOT NULL,
    subject_name  VARCHAR(100) NOT NULL,
    day_of_week   ENUM('Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday') NOT NULL,
    start_time    TIME         NOT NULL,
    end_time      TIME         NOT NULL,
    faculty_name  VARCHAR(100) DEFAULT NULL,
    section_info  VARCHAR(120) DEFAULT NULL,
    status        ENUM('ACTIVE', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    created_by    INT          NOT NULL,
    cancelled_by  INT          DEFAULT NULL,
    cancelled_at  TIMESTAMP    NULL DEFAULT NULL,
    PRIMARY KEY (timetable_id),
    KEY idx_timetable_lookup (classroom_id, day_of_week, status),
    KEY idx_timetable_time (classroom_id, day_of_week, start_time, end_time),
    CONSTRAINT fk_timetable_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (classroom_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_timetable_created_by FOREIGN KEY (created_by)
        REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_timetable_cancelled_by FOREIGN KEY (cancelled_by)
        REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Table 4: reservations
-- Stores classroom reservation bookings (no dummy reservations seeded).
-- ---------------------------------------------------------------------
CREATE TABLE reservations (
    reservation_id   INT          NOT NULL AUTO_INCREMENT,
    classroom_id     INT          NOT NULL,
    user_id          INT          NOT NULL,
    requester_name   VARCHAR(100) NOT NULL,
    reservation_date DATE         NOT NULL,
    start_time       TIME         NOT NULL,
    end_time         TIME         NOT NULL,
    purpose          VARCHAR(150) NOT NULL,
    description      VARCHAR(500) DEFAULT NULL,
    status           ENUM('ACTIVE', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (reservation_id),
    KEY idx_reservations_lookup (classroom_id, reservation_date, status),
    KEY idx_reservations_user (user_id),
    CONSTRAINT fk_reservations_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (classroom_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- Seed Data: Users
-- Demo credentials (documented in README.md):
--   Teacher : teacher1 / Teacher@123
--   CR      : cr1      / CR@123
-- =====================================================================
INSERT INTO users (user_id, name, username, password_hash, role) VALUES
    (1, 'Teacher 1', 'teacher1', 'B/qyMp0AwEnSeZecRAqO4w==:5EX58Uc5KqQK3AmUPYGXsziZqzqWlXBDuXn9Fzg3/yM=', 'TEACHER'),
    (2, 'CR 1',      'cr1',      'MKRYAkucx6fx32+EfBMpWw==:u9PUgz2QU/iRs0DjEfreNH5KdMpURIiivjOL56bmjHU=', 'CR');

-- =====================================================================
-- Seed Data: Five Classrooms
-- =====================================================================
INSERT INTO classrooms (classroom_id, classroom_name, capacity) VALUES
    (1, 'C-206', 60),
    (2, 'C-207', 60),
    (3, 'C-208', 60),
    (4, 'C-209', 60),
    (5, 'C-210', 60);

-- =====================================================================
-- Seed Data: Weekly Timetable (Extracted directly from supplied sheets)
-- Slot timings:
--   Slot 1: 08:00 - 08:55
--   Slot 2: 08:55 - 09:50
--   Slot 3: Sem 1/3 -> 10:20 - 11:15 | Sem 5/7 -> 09:50 - 10:45
--   Slot 4: 11:15 - 12:10
--   Slot 5: 12:10 - 13:05
--   Slot 6: Sem 1/3 -> 14:00 - 14:55 | Sem 5/7 -> 13:05 - 14:00
--   Slot 7: 14:55 - 15:50
--   Slot 8: 15:50 - 16:45
-- =====================================================================

-- ---------------------- Classroom C-206 (41 classes, 7 free) ----------------------
INSERT INTO timetable (classroom_id, subject_name, day_of_week, start_time, end_time, faculty_name, section_info, status, created_by) VALUES
-- Monday (7 occupied, 1 free: Slot 8)
(1, 'SDM_T', 'Monday',    '08:00:00', '08:55:00', 'RSM', 'CSE-C2 CSE-C2-S3-3D', 'ACTIVE', 1),
(1, 'SDM_T', 'Monday',    '08:55:00', '09:50:00', 'RSM', 'CSE-C2 CSE-C2-S3-3D', 'ACTIVE', 1),
(1, 'DST',   'Monday',    '10:20:00', '11:15:00', 'PCV', 'CSE-C2 CSE-C2-S3-3C', 'ACTIVE', 1),
(1, 'CON',   'Monday',    '11:15:00', '12:10:00', 'RM',  'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1),
(1, 'OOM',   'Monday',    '12:10:00', '13:05:00', 'MJ',  'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1),
(1, 'PE',    'Monday',    '13:05:00', '14:00:00', NULL,  'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1),
(1, 'TBD',   'Monday',    '14:55:00', '15:50:00', 'TBD', 'CSE-C2 CSE-C2-S3-3D', 'ACTIVE', 1),
-- Tuesday (8 occupied, 0 free)
(1, 'TBD',   'Tuesday',   '08:00:00', '08:55:00', NULL,  'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'DLC',   'Tuesday',   '08:55:00', '09:50:00', 'VS',  'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'CON',   'Tuesday',   '09:50:00', '10:45:00', 'LLB', 'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(1, 'PE',    'Tuesday',   '11:15:00', '12:10:00', NULL,  'CSE-C2 CSE-C2-S5-5D', 'ACTIVE', 1),
(1, 'CON',   'Tuesday',   '12:10:00', '13:05:00', 'RM',  'CSE-C2 CSE-C2-S5-5D', 'ACTIVE', 1),
(1, 'AIN',   'Tuesday',   '13:05:00', '14:00:00', 'PCH', 'CSE-C2 CSE-C2-S5-5D', 'ACTIVE', 1),
(1, 'DEV',   'Tuesday',   '14:55:00', '15:50:00', 'ARP', 'CSE-C2 CSE-C2-S5-5A', 'ACTIVE', 1),
(1, 'OOM',   'Tuesday',   '15:50:00', '16:45:00', 'SVA', 'CSE-C2 CSE-C2-S5-5A', 'ACTIVE', 1),
-- Wednesday (7 occupied, 1 free: Slot 3)
(1, 'TBD',   'Wednesday', '08:00:00', '08:55:00', NULL,  'CSE-C2 CSE-C2-S3-3D', 'ACTIVE', 1),
(1, 'OOP',   'Wednesday', '08:55:00', '09:50:00', 'MMP', 'CSE-C2 CSE-C2-S3-3D', 'ACTIVE', 1),
(1, 'CON',   'Wednesday', '11:15:00', '12:10:00', 'YGM', 'CSE-C2 CSE-C2-S5-5B', 'ACTIVE', 1),
(1, 'TBD',   'Wednesday', '12:10:00', '13:05:00', NULL,  'CSE-C2 CSE-C2-S5-5B', 'ACTIVE', 1),
(1, 'DEV',   'Wednesday', '13:05:00', '14:00:00', 'ARP', 'CSE-C2 CSE-C2-S5-5B', 'ACTIVE', 1),
(1, 'TBD',   'Wednesday', '14:55:00', '15:50:00', NULL,  'CSE-C2 CSE-C2-S5-5B', 'ACTIVE', 1),
(1, 'TBD',   'Wednesday', '15:50:00', '16:45:00', NULL,  'CSE-C2 CSE-C2-S5-5B', 'ACTIVE', 1),
-- Thursday (7 occupied, 1 free: Slot 8)
(1, 'DST',   'Thursday',  '08:00:00', '08:55:00', 'BSS', 'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'OOP',   'Thursday',  '08:55:00', '09:50:00', 'PK',  'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'OOP',   'Thursday',  '10:20:00', '11:15:00', 'VSR', 'CSE-C2 CSE-C2-S3-3C', 'ACTIVE', 1),
(1, 'PE',    'Thursday',  '11:15:00', '12:10:00', NULL,  'CSE-C2 CSE-C2-S5-5D', 'ACTIVE', 1),
(1, 'DST',   'Thursday',  '12:10:00', '13:05:00', 'PCV', 'CSE-C2 CSE-C2-S3-3C', 'ACTIVE', 1),
(1, 'CON',   'Thursday',  '13:05:00', '14:00:00', 'RM',  'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1),
(1, 'CON',   'Thursday',  '14:55:00', '15:50:00', 'PJR', 'CSE-C2 CSE-C2-S5-5A', 'ACTIVE', 1),
-- Friday (7 occupied, 1 free: Slot 6)
(1, 'TBD',   'Friday',    '08:00:00', '08:55:00', 'TBD', 'CSE-C2 CSE-C2-S3-3A', 'ACTIVE', 1),
(1, 'OOP',   'Friday',    '08:55:00', '09:50:00', 'MMP', 'CSE-C2 CSE-C2-S3-3A', 'ACTIVE', 1),
(1, 'DLC',   'Friday',    '10:20:00', '11:15:00', 'VS',  'CSE-C2 CSE-C2-S3-3A', 'ACTIVE', 1),
(1, 'OOM',   'Friday',    '11:15:00', '12:10:00', 'SHR', 'CSE-C5 CSE-C5-S5-5D', 'ACTIVE', 1),
(1, 'SDM',   'Friday',    '12:10:00', '13:05:00', 'BK',  'CSE-C1 CSE-C1-S3-3D', 'ACTIVE', 1),
(1, 'CON',   'Friday',    '14:55:00', '15:50:00', 'YGM', 'CSE-C2 CSE-C2-S5-5E', 'ACTIVE', 1),
(1, 'OOM',   'Friday',    '15:50:00', '16:45:00', 'MAT', 'CSE-C2 CSE-C2-S5-5E', 'ACTIVE', 1),
-- Saturday (5 occupied, 3 free: Slots 6, 7, 8)
(1, 'TBD',   'Saturday',  '08:00:00', '08:55:00', 'TBD', 'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'TBD',   'Saturday',  '08:55:00', '09:50:00', 'TBD', 'CSE-C2 CSE-C2-S3-3E', 'ACTIVE', 1),
(1, 'OOP',   'Saturday',  '10:20:00', '11:15:00', 'VSR', 'CSE-C2 CSE-C2-S3-3C', 'ACTIVE', 1),
(1, 'DEV',   'Saturday',  '11:15:00', '12:10:00', 'MNH', 'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1),
(1, 'AIN',   'Saturday',  '12:10:00', '13:05:00', 'PCH', 'CSE-C2 CSE-C2-S5-5C', 'ACTIVE', 1);

-- ---------------------- Classroom C-207 (32 classes, 16 free) ----------------------
INSERT INTO timetable (classroom_id, subject_name, day_of_week, start_time, end_time, faculty_name, section_info, status, created_by) VALUES
-- Monday (6 occupied, 2 free: Slots 7, 8)
(2, 'OOP',   'Monday',    '08:00:00', '08:55:00', 'AV',  'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(2, 'DST',   'Monday',    '08:55:00', '09:50:00', 'SKV', 'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(2, 'OOP',   'Monday',    '10:20:00', '11:15:00', 'MM',  'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'CON',   'Monday',    '11:15:00', '12:10:00', 'PRS', 'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
(2, 'OOM',   'Monday',    '12:10:00', '13:05:00', 'AHK', 'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
(2, 'PE',    'Monday',    '13:05:00', '14:00:00', NULL,  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
-- Tuesday (7 occupied, 1 free: Slot 8)
(2, 'DLC',   'Tuesday',   '08:00:00', '08:55:00', 'VHT', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'DLC',   'Tuesday',   '08:55:00', '09:50:00', 'VHT', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'DBMS',  'Tuesday',   '10:20:00', '11:15:00', 'RCK', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(2, 'PE',    'Tuesday',   '11:15:00', '12:10:00', NULL,  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(2, 'AIN',   'Tuesday',   '12:10:00', '13:05:00', 'SP',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(2, 'DEV',   'Tuesday',   '13:05:00', '14:00:00', 'TD',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(2, 'OOM',   'Tuesday',   '14:55:00', '15:50:00', 'AHK', 'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
-- Wednesday (4 occupied, 4 free: Slots 1, 6, 7, 8)
(2, 'DST',   'Wednesday', '08:55:00', '09:50:00', 'PSV', 'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'OOP',   'Wednesday', '10:20:00', '11:15:00', 'MM',  'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'DBMS',  'Wednesday', '11:15:00', '12:10:00', 'RCK', 'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'DLC',   'Wednesday', '12:10:00', '13:05:00', 'SRS', 'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
-- Thursday (7 occupied, 1 free: Slot 6)
(2, 'DBMS',  'Thursday',  '08:00:00', '08:55:00', 'DSS', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'DST',   'Thursday',  '08:55:00', '09:50:00', 'GN',  'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'DLC',   'Thursday',  '10:20:00', '11:15:00', 'VHT', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'PE',    'Thursday',  '11:15:00', '12:10:00', NULL,  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
(2, 'SDM',   'Thursday',  '12:10:00', '13:05:00', 'PMN', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(2, 'DEV_T', 'Thursday',  '14:55:00', '15:50:00', 'TD',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(2, 'DEV_T', 'Thursday',  '15:50:00', '16:45:00', 'TD',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
-- Friday (6 occupied, 2 free: Slots 7, 8)
(2, 'SDM_T', 'Friday',    '08:00:00', '08:55:00', 'LHA', 'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'SDM_T', 'Friday',    '08:55:00', '09:50:00', 'LHA', 'CSE-C3 CSE-C3-S3-3D', 'ACTIVE', 1),
(2, 'DST',   'Friday',    '10:20:00', '11:15:00', 'SKV', 'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(2, 'DBMS',  'Friday',    '11:15:00', '12:10:00', 'DSS', 'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(2, 'OOP',   'Friday',    '12:10:00', '13:05:00', 'AV',  'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(2, 'SDM',   'Friday',    '14:00:00', '14:55:00', 'VBT', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
-- Saturday (2 occupied, 6 free: Slots 1, 2, 5, 6, 7, 8)
(2, 'DEV',   'Saturday',  '09:50:00', '10:45:00', NULL,  'CSE-C3 CSE-C3-S5-5A', 'ACTIVE', 1),
(2, 'AIN',   'Saturday',  '11:15:00', '12:10:00', 'SD',  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1);

-- ---------------------- Classroom C-208 (28 classes, 20 free) ----------------------
INSERT INTO timetable (classroom_id, subject_name, day_of_week, start_time, end_time, faculty_name, section_info, status, created_by) VALUES
-- Monday (6 occupied, 2 free: Slots 7, 8)
(3, 'OOP',   'Monday',    '08:00:00', '08:55:00', 'MM',  'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(3, 'DBMS',  'Monday',    '08:55:00', '09:50:00', 'DSS', 'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(3, 'DST',   'Monday',    '10:20:00', '11:15:00', 'SA',  'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'DBMS',  'Monday',    '11:15:00', '12:10:00', 'RCK', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'DLC',   'Monday',    '12:10:00', '13:05:00', 'SRS', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'TBD',   'Monday',    '13:05:00', '14:00:00', 'TBD', 'CSE-C3 CSE-C3-S7-7C', 'ACTIVE', 1),
-- Tuesday (5 occupied, 3 free: Slots 1, 7, 8)
(3, 'SDM',   'Tuesday',   '08:55:00', '09:50:00', 'VBT', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'OOP',   'Tuesday',   '10:20:00', '11:15:00', 'MM',  'CSE-C3 CSE-C3-S3-3B', 'ACTIVE', 1),
(3, 'PE',    'Tuesday',   '11:15:00', '12:10:00', NULL,  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
(3, 'DEV_T', 'Tuesday',   '12:10:00', '13:05:00', 'LN',  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
(3, 'DEV_T', 'Tuesday',   '13:05:00', '14:00:00', 'LN',  'CSE-C3 CSE-C3-S5-5D', 'ACTIVE', 1),
-- Wednesday (5 occupied, 3 free: Slots 3, 4, 8)
(3, 'DLC',   'Wednesday', '08:00:00', '08:55:00', 'SRS', 'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'DST',   'Wednesday', '08:55:00', '09:50:00', 'SA',  'CSE-C3 CSE-C3-S3-3A', 'ACTIVE', 1),
(3, 'AIN',   'Wednesday', '12:10:00', '13:05:00', 'SP',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(3, 'OOM',   'Wednesday', '13:05:00', '14:00:00', 'AHK', 'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(3, 'AIN',   'Wednesday', '14:55:00', '15:50:00', 'SD',  'CSE-C3 CSE-C3-S5-5C', 'ACTIVE', 1),
-- Thursday (5 occupied, 3 free: Slots 3, 7, 8)
(3, 'DST',   'Thursday',  '08:00:00', '08:55:00', 'SKV', 'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(3, 'OOP',   'Thursday',  '08:55:00', '09:50:00', 'AV',  'CSE-C3 CSE-C3-S3-3C', 'ACTIVE', 1),
(3, 'PE',    'Thursday',  '11:15:00', '12:10:00', NULL,  'CSE-C3 CSE-C3-S5-5C', 'ACTIVE', 1),
(3, 'CON',   'Thursday',  '12:10:00', '13:05:00', 'RGV', 'CSE-C3 CSE-C3-S5-5C', 'ACTIVE', 1),
(3, 'CON',   'Thursday',  '13:05:00', '14:00:00', 'RGV', 'CSE-C3 CSE-C3-S5-5C', 'ACTIVE', 1),
-- Friday (4 occupied, 4 free: Slots 1, 2, 7, 8)
(3, 'TBD',   'Friday',    '09:50:00', '10:45:00', 'TBD', 'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(3, 'OOM',   'Friday',    '11:15:00', '12:10:00', 'AHK', 'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(3, 'CON',   'Friday',    '12:10:00', '13:05:00', 'LLB', 'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
(3, 'AIN',   'Friday',    '13:05:00', '14:00:00', 'SP',  'CSE-C3 CSE-C3-S5-5B', 'ACTIVE', 1),
-- Saturday (3 occupied, 5 free: Slots 1, 2, 6, 7, 8)
(3, 'DLC',   'Saturday',  '10:20:00', '11:15:00', 'SS',  'CSE-C5 CSE-C5-S3-3C', 'ACTIVE', 1),
(3, 'DST',   'Saturday',  '11:15:00', '12:10:00', 'AAS', 'CSE-C5 CSE-C5-S3-3C', 'ACTIVE', 1),
(3, 'DBMS',  'Saturday',  '12:10:00', '13:05:00', 'LS',  'CSE-C5 CSE-C5-S3-3C', 'ACTIVE', 1);

-- ---------------------- Classroom C-209 (37 classes, 11 free) ----------------------
INSERT INTO timetable (classroom_id, subject_name, day_of_week, start_time, end_time, faculty_name, section_info, status, created_by) VALUES
-- Monday (8 occupied, 0 free)
(4, 'DST',   'Monday',    '08:00:00', '08:55:00', 'PSV',  'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'SDM',   'Monday',    '08:55:00', '09:50:00', NULL,   'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'DLC',   'Monday',    '10:20:00', '11:15:00', 'SRS',  'CSE-C3 CSE-C3-S3-3C',  'ACTIVE', 1),
(4, 'SDM_T', 'Monday',    '11:15:00', '12:10:00', 'AH',   'CSE-C3 CSE-C3-S3-3C',  'ACTIVE', 1),
(4, 'SDM_T', 'Monday',    '12:10:00', '13:05:00', 'AH',   'CSE-C3 CSE-C3-S3-3C',  'ACTIVE', 1),
(4, 'TBD',   'Monday',    '13:05:00', '14:00:00', 'TBD',  'CSE-C5 CSE-C5-S7-7E1', 'ACTIVE', 1),
(4, 'DEV_T', 'Monday',    '14:55:00', '15:50:00', 'LN',   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'DEV_T', 'Monday',    '15:50:00', '16:45:00', 'LN',   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
-- Tuesday (7 occupied, 1 free: Slot 1)
(4, 'OOP',   'Tuesday',   '08:55:00', '09:50:00', 'MM',   'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'DLC',   'Tuesday',   '10:20:00', '11:15:00', 'VHT',  'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'PE',    'Tuesday',   '11:15:00', '12:10:00', NULL,   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'OOM',   'Tuesday',   '12:10:00', '13:05:00', NULL,   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'CON',   'Tuesday',   '13:05:00', '14:00:00', 'DSKS', 'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'OOM',   'Tuesday',   '14:55:00', '15:50:00', 'PMN',  'CSE-C4 CSE-C4-S5-5C',  'ACTIVE', 1),
(4, 'CON',   'Tuesday',   '15:50:00', '16:45:00', 'RV',   'CSE-C4 CSE-C4-S5-5C',  'ACTIVE', 1),
-- Wednesday (6 occupied, 2 free: Slots 3, 8)
(4, 'SDM_T', 'Wednesday', '08:00:00', '08:55:00', 'PMN',  'CSE-C3 CSE-C3-S3-3B',  'ACTIVE', 1),
(4, 'SDM_T', 'Wednesday', '08:55:00', '09:50:00', 'PMN',  'CSE-C3 CSE-C3-S3-3B',  'ACTIVE', 1),
(4, 'DEV',   'Wednesday', '11:15:00', '12:10:00', 'LN',   'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
(4, 'CON',   'Wednesday', '12:10:00', '13:05:00', 'PRS',  'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
(4, 'AIN',   'Wednesday', '13:05:00', '14:00:00', 'SD',   'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
(4, 'AIN',   'Wednesday', '14:55:00', '15:50:00', 'SP',   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
-- Thursday (8 occupied, 0 free)
(4, 'DLC',   'Thursday',  '08:00:00', '08:55:00', 'VHT',  'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'DLC',   'Thursday',  '08:55:00', '09:50:00', 'VHT',  'CSE-C3 CSE-C3-S3-3D',  'ACTIVE', 1),
(4, 'AIN',   'Thursday',  '09:50:00', '10:45:00', 'SP',   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'PE',    'Thursday',  '11:15:00', '12:10:00', NULL,   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'DEV',   'Thursday',  '12:10:00', '13:05:00', NULL,   'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'CON',   'Thursday',  '13:05:00', '14:00:00', 'DSKS', 'CSE-C3 CSE-C3-S5-5A',  'ACTIVE', 1),
(4, 'AIN',   'Thursday',  '14:55:00', '15:50:00', 'SD',   'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
(4, 'AIN',   'Thursday',  '15:50:00', '16:45:00', 'SD',   'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
-- Friday (6 occupied, 2 free: Slots 3, 8)
(4, 'DST',   'Friday',    '08:00:00', '08:55:00', 'GN',   'CSE-C3 CSE-C3-S3-3B',  'ACTIVE', 1),
(4, 'OOP',   'Friday',    '08:55:00', '09:50:00', 'MM',   'CSE-C3 CSE-C3-S3-3B',  'ACTIVE', 1),
(4, 'CON',   'Friday',    '11:15:00', '12:10:00', 'RGV',  'CSE-C3 CSE-C3-S5-5C',  'ACTIVE', 1),
(4, 'DEV_T', 'Friday',    '12:10:00', '13:05:00', 'TD',   'CSE-C3 CSE-C3-S5-5C',  'ACTIVE', 1),
(4, 'DEV_T', 'Friday',    '13:05:00', '14:00:00', 'TD',   'CSE-C3 CSE-C3-S5-5C',  'ACTIVE', 1),
(4, 'CON',   'Friday',    '14:55:00', '15:50:00', 'PRS',  'CSE-C3 CSE-C3-S5-5D',  'ACTIVE', 1),
-- Saturday (2 occupied, 6 free: Slots 1, 2, 5, 6, 7, 8)
(4, 'AIN',   'Saturday',  '09:50:00', '10:45:00', 'SWS',  'CSE-C2 CSE-C2-S5-5A',  'ACTIVE', 1),
(4, 'CON',   'Saturday',  '11:15:00', '12:10:00', 'RV',   'CSE-C4 CSE-C4-S5-5C',  'ACTIVE', 1);

-- ---------------------- Classroom C-210 (35 classes, 13 free) ----------------------
INSERT INTO timetable (classroom_id, subject_name, day_of_week, start_time, end_time, faculty_name, section_info, status, created_by) VALUES
-- Monday (8 occupied, 0 free)
(5, 'OOP',   'Monday',    '08:00:00', '08:55:00', 'VJK', 'CSE-C4 CSE-C4-S3-3E', 'ACTIVE', 1),
(5, 'DBMS',  'Monday',    '08:55:00', '09:50:00', 'VAJ', 'CSE-C4 CSE-C4-S3-3E', 'ACTIVE', 1),
(5, 'DST',   'Monday',    '10:20:00', '11:15:00', 'RKB', 'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'OOP',   'Monday',    '11:15:00', '12:10:00', 'CGR', 'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'TBD',   'Monday',    '12:10:00', '13:05:00', NULL,  'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'PE',    'Monday',    '13:05:00', '14:00:00', NULL,  'CSE-C4 CSE-C4-S5-5B', 'ACTIVE', 1),
(5, 'AIN',   'Monday',    '14:55:00', '15:50:00', 'ST',  'CSE-C4 CSE-C4-S5-5C', 'ACTIVE', 1),
(5, 'TBD',   'Monday',    '15:50:00', '16:45:00', 'TBD', 'CSE-C4 CSE-C4-S5-5C', 'ACTIVE', 1),
-- Tuesday (6 occupied, 2 free: Slots 3, 7)
(5, 'SDM',   'Tuesday',   '08:00:00', '08:55:00', 'RSM', 'CSE-C4 CSE-C4-S3-3D', 'ACTIVE', 1),
(5, 'OOP',   'Tuesday',   '08:55:00', '09:50:00', 'SCS', 'CSE-C4 CSE-C4-S3-3D', 'ACTIVE', 1),
(5, 'PE',    'Tuesday',   '11:15:00', '12:10:00', NULL,  'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
(5, 'DEV',   'Tuesday',   '12:10:00', '13:05:00', 'VA',  'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
(5, 'AIN',   'Tuesday',   '13:05:00', '14:00:00', 'SHK', 'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
(5, 'TBD',   'Tuesday',   '15:50:00', '16:45:00', 'TBD', 'CSE-C4 CSE-C4-S5-5D', 'ACTIVE', 1),
-- Wednesday (4 occupied, 4 free: Slots 1, 2, 7, 8)
(5, 'DBMS',  'Wednesday', '10:20:00', '11:15:00', 'BPA', 'CSE-C4 CSE-C4-S3-3D', 'ACTIVE', 1),
(5, 'OOM',   'Wednesday', '11:15:00', '12:10:00', 'PMN', 'CSE-C4 CSE-C4-S5-5C', 'ACTIVE', 1),
(5, 'DEV_T', 'Wednesday', '12:10:00', '13:05:00', NULL,  'CSE-C4 CSE-C4-S5-5C', 'ACTIVE', 1),
(5, 'DEV_T', 'Wednesday', '13:05:00', '14:00:00', NULL,  'CSE-C4 CSE-C4-S5-5C', 'ACTIVE', 1),
-- Thursday (7 occupied, 1 free: Slot 8)
(5, 'TBD',   'Thursday',  '08:00:00', '08:55:00', NULL,  'CSE-C4 CSE-C4-S3-3B', 'ACTIVE', 1),
(5, 'SDM',   'Thursday',  '08:55:00', '09:50:00', 'UV',  'CSE-C4 CSE-C4-S3-3B', 'ACTIVE', 1),
(5, 'DLC',   'Thursday',  '10:20:00', '11:15:00', 'SNP', 'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'TBD',   'Thursday',  '11:15:00', '12:10:00', 'TBD', 'CSE-C4 CSE-C4-S7-7D', 'ACTIVE', 1),
(5, 'DST',   'Thursday',  '12:10:00', '13:05:00', 'RAD', 'CSE-C4 CSE-C4-S3-3D', 'ACTIVE', 1),
(5, 'SDM',   'Thursday',  '14:00:00', '14:55:00', 'UV',  'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'CON',   'Thursday',  '14:55:00', '15:50:00', 'ANU', 'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
-- Friday (6 occupied, 2 free: Slots 1, 2)
(5, 'SDM',   'Friday',    '10:20:00', '11:15:00', 'UV',  'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'DBMS',  'Friday',    '11:15:00', '12:10:00', 'ARC', 'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'OOP',   'Friday',    '12:10:00', '13:05:00', 'CGR', 'CSE-C4 CSE-C4-S3-3A', 'ACTIVE', 1),
(5, 'CON',   'Friday',    '13:05:00', '14:00:00', 'ANU', 'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
(5, 'DEV_T', 'Friday',    '14:55:00', '15:50:00', 'VA',  'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
(5, 'DEV_T', 'Friday',    '15:50:00', '16:45:00', 'VA',  'CSE-C4 CSE-C4-S5-5E', 'ACTIVE', 1),
-- Saturday (4 occupied, 4 free: Slots 1, 6, 7, 8)
(5, 'DEV',   'Saturday',  '08:55:00', '09:50:00', 'CR',  'CSE-C4 CSE-C4-S5-5D', 'ACTIVE', 1),
(5, 'CON',   'Saturday',  '09:50:00', '10:45:00', 'RV',  'CSE-C4 CSE-C4-S5-5D', 'ACTIVE', 1),
(5, 'TBD',   'Saturday',  '11:15:00', '12:10:00', 'TBD', 'CSE-C4 CSE-C4-S5-5D', 'ACTIVE', 1),
(5, 'TBD',   'Saturday',  '12:10:00', '13:05:00', 'TBD', 'CSE-C4 CSE-C4-S5-5D', 'ACTIVE', 1);
