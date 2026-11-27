package com.attendance.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
        @NotBlank @Size(max = 100) String subjectName,
        @Size(max = 10) String grade,
        @Size(max = 50) String track,
        @Size(max = 20) String section
) {
}
