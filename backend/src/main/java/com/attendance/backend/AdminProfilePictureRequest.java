package com.attendance.backend;

import jakarta.validation.constraints.Size;

public record AdminProfilePictureRequest(
        @Size(max = 350_000) String imageData
) {
}
