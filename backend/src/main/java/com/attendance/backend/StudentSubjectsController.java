package com.attendance.backend;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/subjects")
public class StudentSubjectsController {
    private final StudentAccountService studentAccountService;
    private final MasterAdminManagementService managementService;

    public StudentSubjectsController(
            StudentAccountService studentAccountService,
            MasterAdminManagementService managementService
    ) {
        this.studentAccountService = studentAccountService;
        this.managementService = managementService;
    }

    @GetMapping
    public List<SubjectSummary> getEnrolledSubjects(Authentication authentication) {
        String studentId = studentAccountService.getStudentAccount(authentication.getName()).studentId();
        return managementService.getStudentSubjects(studentId);
    }
}
