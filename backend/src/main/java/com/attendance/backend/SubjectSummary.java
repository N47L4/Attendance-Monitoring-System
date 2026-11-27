package com.attendance.backend;

public record SubjectSummary(
        int subjectId,
        String subjectName,
        String grade,
        String track,
        String section
) {
}
