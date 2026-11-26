-- Run once after add-master-admin-management.sql.
USE `attendance_monitoring`;

CREATE TABLE `subject_attendance` (
    `subject_id` INT NOT NULL,
    `student_id` VARCHAR(30) NOT NULL,
    `attendance_date` DATE NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    PRIMARY KEY (`subject_id`, `student_id`, `attendance_date`),
    KEY `idx_subject_attendance_student_date` (`student_id`, `attendance_date`),
    CONSTRAINT `fk_subject_attendance_subject`
        FOREIGN KEY (`subject_id`) REFERENCES `subject` (`subject_id`),
    CONSTRAINT `fk_subject_attendance_student`
        FOREIGN KEY (`student_id`) REFERENCES `student` (`student_id`),
    CONSTRAINT `chk_subject_attendance_status`
        CHECK (`status` IN ('Present', 'Late', 'Absent', 'No Class'))
) ENGINE=InnoDB;
