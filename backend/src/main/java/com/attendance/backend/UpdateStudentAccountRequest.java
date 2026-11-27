package com.attendance.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateStudentAccountRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(max = 72) String currentPassword,
        @Size(max = 72) String newPassword
) {
}
