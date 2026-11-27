package com.attendance.backend;

public record ManagedStudentAccount(
        String studentId,
        String username,
        String fullName,
        String grade,
        String track,
        String section,
        String accountStatus
) {
}
