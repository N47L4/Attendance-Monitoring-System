package com.attendance.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStudentAccountRequest(
        @NotBlank @Size(max = 30) String studentId,
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(min = 8, max = 72) String initialPassword,
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(max = 10) String grade,
        @NotBlank @Size(max = 50) String track,
        @NotBlank @Size(max = 20) String section
) {
}
