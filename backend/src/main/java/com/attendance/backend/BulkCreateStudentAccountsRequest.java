package com.attendance.backend;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record BulkCreateStudentAccountsRequest(
        @NotEmpty @Size(max = 250) List<@Valid StudentAccountImportRow> students
) {
}
