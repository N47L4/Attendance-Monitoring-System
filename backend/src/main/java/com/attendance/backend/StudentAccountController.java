package com.attendance.backend;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/students")
public class StudentAccountController {
    private final StudentAccountService studentAccountService;

    public StudentAccountController(StudentAccountService studentAccountService) {
        this.studentAccountService = studentAccountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentAccountResponse createStudentAccount(
            @Valid @RequestBody CreateStudentAccountRequest request
    ) {
        return studentAccountService.createAccount(request);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public List<TemporaryStudentCredential> createStudentAccounts(
            @Valid @RequestBody BulkCreateStudentAccountsRequest request
    ) {
        return studentAccountService.createAccounts(request);
    }
}
