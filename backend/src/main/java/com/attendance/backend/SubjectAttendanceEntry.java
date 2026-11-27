package com.attendance.backend;

public record SubjectAttendanceEntry(
        String studentId,
        String fullName,
        String grade,
        String track,
        String section,
        String status
) {
}
