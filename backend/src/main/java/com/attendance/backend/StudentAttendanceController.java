package com.attendance.backend;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/attendance")
public class StudentAttendanceController {
    private final SubjectAttendanceService attendanceService;

    public StudentAttendanceController(SubjectAttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public List<StudentAttendanceHistoryEntry> getAttendanceHistory(Authentication authentication) {
        return attendanceService.getStudentAttendanceHistory(authentication.getName());
    }
}
