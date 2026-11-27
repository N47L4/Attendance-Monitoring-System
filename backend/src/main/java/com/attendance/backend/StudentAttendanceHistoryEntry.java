package com.attendance.backend;

import java.time.LocalDate;

public record StudentAttendanceHistoryEntry(
        LocalDate attendanceDate,
        int subjectId,
        String subjectName,
        String status
) {
}
