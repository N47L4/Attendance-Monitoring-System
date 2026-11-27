package com.attendance.backend;

public record TemporaryStudentCredential(
        String studentId,
        String username,
        String fullName,
        String initialPassword
) {
}
