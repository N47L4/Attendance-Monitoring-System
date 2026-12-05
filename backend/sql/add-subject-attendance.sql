-- Run once after student_subject_enrollment has been created.
USE `attendance_monitoring`;

CREATE TABLE `subject_attendance` (
    `enrollment_id` BIGINT NOT NULL,
    `attendance_date` DATE NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    PRIMARY KEY (`enrollment_id`, `attendance_date`),
    CONSTRAINT `fk_subject_attendance_enrollment`
        FOREIGN KEY (`enrollment_id`) REFERENCES `student_subject_enrollment` (`enrollment_id`),
    CONSTRAINT `chk_subject_attendance_status`
        CHECK (`status` IN ('Present', 'Late', 'Absent', 'No Class'))
) ENGINE=InnoDB;
