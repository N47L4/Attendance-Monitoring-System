package com.attendance.backend;

public record LoginResponse(
        String username,
        String authority,
        String studentId,
        String fullName,
        boolean mustChangePassword
) {
}
