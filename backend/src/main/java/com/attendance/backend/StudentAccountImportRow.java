package com.attendance.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentAccountImportRow(
        @NotBlank @Size(max = 30) String studentId,
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(max = 10) String grade,
        @NotBlank @Size(max = 50) String track,
        @NotBlank @Size(max = 20) String section
) {
}
