package com.attendance.backend;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/account")
public class StudentAccountProfileController {
    private final StudentAccountService studentAccountService;

    public StudentAccountProfileController(StudentAccountService studentAccountService) {
        this.studentAccountService = studentAccountService;
    }

    @GetMapping
    public StudentAccountResponse getAccount(Authentication authentication) {
        return studentAccountService.getStudentAccount(authentication.getName());
    }

    @PutMapping
    public StudentAccountResponse updateAccount(
            Authentication authentication,
            @Valid @RequestBody UpdateStudentAccountRequest request
    ) {
        return studentAccountService.updateOwnAccount(authentication.getName(), request);
    }
}
