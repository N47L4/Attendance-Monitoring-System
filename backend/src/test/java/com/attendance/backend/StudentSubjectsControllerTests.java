package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

class StudentSubjectsControllerTests {
    @Test
    void returnsSubjectsForTheAuthenticatedStudent() {
        StudentAccountService studentAccountService = mock(StudentAccountService.class);
        MasterAdminManagementService managementService = mock(MasterAdminManagementService.class);
        StudentAccountResponse account = new StudentAccountResponse(
                "student-104",
                "student-user",
                "Student User",
                "11",
                "STEM",
                "A",
                false
        );
        List<SubjectSummary> subjects = List.of(
                new SubjectSummary(7, "Biology", "11", "STEM", "A"),
                new SubjectSummary(3, "Communication", "11", "STEM", "A")
        );
        when(studentAccountService.getStudentAccount("student-user")).thenReturn(account);
        when(managementService.getStudentSubjects("student-104")).thenReturn(subjects);
        StudentSubjectsController controller = new StudentSubjectsController(
                studentAccountService,
                managementService
        );

        List<SubjectSummary> response = controller.getEnrolledSubjects(
                new UsernamePasswordAuthenticationToken("student-user", "credentials")
        );

        assertEquals(subjects, response);
        verify(managementService).getStudentSubjects("student-104");
    }
}
