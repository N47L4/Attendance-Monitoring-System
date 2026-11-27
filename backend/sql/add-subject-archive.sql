-- Run once to enable archiving subject offerings without removing their history.
USE `attendance_monitoring`;

ALTER TABLE `subject`
    ADD COLUMN `is_archived` BOOLEAN NOT NULL DEFAULT FALSE;
