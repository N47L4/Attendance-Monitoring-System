-- Back up the database and stop the backend before running this one-time migration.
USE `attendance_monitoring`;

ALTER TABLE `subject_attendance`
    ADD COLUMN `enrollment_id` BIGINT NULL FIRST;

-- Only assign an ID when exactly one enrollment covered the attendance date.
UPDATE `subject_attendance` a
SET a.`enrollment_id` = (
    SELECT CASE WHEN COUNT(*) = 1 THEN MIN(e.`enrollment_id`) ELSE NULL END
    FROM `student_subject_enrollment` e
    WHERE e.`student_id` = a.`student_id`
      AND e.`subject_id` = a.`subject_id`
      AND a.`attendance_date` >= e.`start_date`
      AND (e.`end_date` IS NULL OR a.`attendance_date` < e.`end_date`)
);

-- This must return zero rows before the final ALTER TABLE is run.
SELECT `subject_id`, `student_id`, `attendance_date`
FROM `subject_attendance`
WHERE `enrollment_id` IS NULL;

ALTER TABLE `subject_attendance`
    MODIFY COLUMN `enrollment_id` BIGINT NOT NULL,
    DROP FOREIGN KEY `fk_subject_attendance_subject`,
    DROP FOREIGN KEY `fk_subject_attendance_student`,
    DROP INDEX `idx_subject_attendance_student_date`,
    DROP PRIMARY KEY,
    DROP COLUMN `subject_id`,
    DROP COLUMN `student_id`,
    ADD PRIMARY KEY (`enrollment_id`, `attendance_date`),
    ADD CONSTRAINT `fk_subject_attendance_enrollment`
        FOREIGN KEY (`enrollment_id`)
        REFERENCES `student_subject_enrollment` (`enrollment_id`);
