package com.attendance.backend;

import java.time.LocalDate;

public record SubjectAttendanceReportEntry(
        LocalDate attendanceDate,
        String studentId,
        String fullName,
        String status
) {
}
