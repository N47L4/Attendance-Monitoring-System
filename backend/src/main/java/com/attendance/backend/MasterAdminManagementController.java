package com.attendance.backend;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/management")
public class MasterAdminManagementController {
    private final MasterAdminManagementService managementService;

    public MasterAdminManagementController(MasterAdminManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping("/students")
    public List<ManagedStudentAccount> listStudents() {
        return managementService.listStudents();
    }

    @GetMapping("/admins")
    public List<ManagedAdminAccount> listAdmins() {
        return managementService.listAdmins();
    }

    @PostMapping("/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public TemporaryAccountPassword createAdmin(
            @Valid @RequestBody CreateAdminAccountRequest request
    ) {
        return managementService.createAdminAccount(request);
    }

    @PostMapping("/students/{studentId}/reset-password")
    public TemporaryAccountPassword resetStudentPassword(@PathVariable("studentId") String studentId) {
        return managementService.resetStudentPassword(studentId);
    }

    @PostMapping("/admins/{adminId}/reset-password")
    public TemporaryAccountPassword resetAdminPassword(@PathVariable("adminId") int adminId) {
        return managementService.resetAdminPassword(adminId);
    }

    @PutMapping("/students/{studentId}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStudentStatus(
            @PathVariable("studentId") String studentId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        managementService.updateStudentStatus(studentId, request);
    }

    @PutMapping("/admins/{adminId}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateAdminStatus(
            @PathVariable("adminId") int adminId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        managementService.updateAdminStatus(adminId, request);
    }

    @GetMapping("/subjects")
    public List<SubjectSummary> listSubjects() {
        return managementService.listSubjects();
    }

    @GetMapping("/subjects/archived")
    public List<SubjectSummary> listArchivedSubjects() {
        return managementService.listArchivedSubjects();
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectSummary createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return managementService.createSubject(request);
    }

    @DeleteMapping("/subjects/{subjectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveSubject(@PathVariable("subjectId") int subjectId) {
        managementService.archiveSubject(subjectId);
    }

    @PutMapping("/subjects/{subjectId}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreSubject(@PathVariable("subjectId") int subjectId) {
        managementService.restoreSubject(subjectId);
    }

    @GetMapping("/students/{studentId}/subjects")
    public List<SubjectSummary> getStudentSubjects(@PathVariable("studentId") String studentId) {
        return managementService.getStudentSubjects(studentId);
    }

    @PutMapping("/students/{studentId}/subjects")
    public List<SubjectSummary> replaceStudentSubjects(
            @PathVariable("studentId") String studentId,
            @Valid @RequestBody StudentSubjectEnrollmentRequest request
    ) {
        return managementService.replaceStudentSubjects(studentId, request);
    }
}
