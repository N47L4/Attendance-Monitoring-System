package com.attendance.backend;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SaveSubjectAttendanceRequest(
        @NotNull @Positive Integer subjectId,
        @NotNull LocalDate attendanceDate,
        @NotEmpty List<@Valid Entry> entries
) {
    public record Entry(
            @NotBlank @Size(max = 30) String studentId,
            @NotBlank @Size(max = 20) String status
    ) {
    }
}
