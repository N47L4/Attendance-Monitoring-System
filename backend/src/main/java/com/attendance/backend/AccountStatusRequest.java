package com.attendance.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AccountStatusRequest(
        @NotBlank @Pattern(regexp = "active|disabled") String accountStatus
) {
}
