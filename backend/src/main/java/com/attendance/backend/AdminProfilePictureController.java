package com.attendance.backend;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/profile-picture")
public class AdminProfilePictureController {
    private final AdminProfilePictureService adminProfilePictureService;

    public AdminProfilePictureController(AdminProfilePictureService adminProfilePictureService) {
        this.adminProfilePictureService = adminProfilePictureService;
    }

    @GetMapping
    public AdminProfilePictureResponse getProfilePicture(Authentication authentication) {
        return adminProfilePictureService.getProfilePicture(authentication.getName());
    }

    @PutMapping
    public AdminProfilePictureResponse updateProfilePicture(
            Authentication authentication,
            @Valid @RequestBody AdminProfilePictureRequest request
    ) {
        return adminProfilePictureService.updateProfilePicture(authentication.getName(), request.imageData());
    }
}
