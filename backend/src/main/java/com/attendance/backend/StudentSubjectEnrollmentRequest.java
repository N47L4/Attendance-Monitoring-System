package com.attendance.backend;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StudentSubjectEnrollmentRequest(
        @NotNull @Size(max = 100) List<@NotNull @Positive Integer> subjectIds
) {
}
