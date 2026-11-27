package com.attendance.backend;

public record TemporaryAccountPassword(
        String accountType,
        String identifier,
        String username,
        String fullName,
        String temporaryPassword
) {
}
