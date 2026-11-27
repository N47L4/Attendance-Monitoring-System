package com.attendance.backend;

public record ManagedAdminAccount(
        int adminId,
        String username,
        String fullName,
        String position,
        String accountStatus
) {
}
