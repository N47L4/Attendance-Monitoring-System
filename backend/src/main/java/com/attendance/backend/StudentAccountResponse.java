package com.attendance.backend;

public record StudentAccountResponse(
        String studentId,
        String username,
        String fullName,
        String grade,
        String track,
        String section,
        boolean mustChangePassword
) {
}
