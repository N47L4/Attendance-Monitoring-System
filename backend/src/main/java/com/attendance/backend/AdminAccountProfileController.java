package com.attendance.backend;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/account/password")
public class AdminAccountProfileController {
    private final MasterAdminManagementService managementService;

    public AdminAccountProfileController(MasterAdminManagementService managementService) {
        this.managementService = managementService;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangeAdminPasswordRequest request
    ) {
        managementService.changeOwnPassword(authentication.getName(), request);
    }
}
