package com.attendance.backend;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/attendance")
public class AdminAttendanceController {
    private final SubjectAttendanceService attendanceService;

    public AdminAttendanceController(SubjectAttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/subjects")
    public List<SubjectSummary> listSubjects() {
        return attendanceService.listSubjects();
    }

    @GetMapping("/records")
    public List<SubjectAttendanceEntry> getSubjectAttendance(
            @RequestParam("subjectId") int subjectId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate
    ) {
        return attendanceService.getSubjectAttendance(subjectId, attendanceDate);
    }

    @GetMapping("/report")
    public List<SubjectAttendanceReportEntry> getSubjectAttendanceReport(
            @RequestParam("subjectId") int subjectId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return attendanceService.getSubjectAttendanceReport(subjectId, fromDate, toDate);
    }

    @PutMapping("/records")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveSubjectAttendance(@Valid @RequestBody SaveSubjectAttendanceRequest request) {
        attendanceService.saveSubjectAttendance(request);
    }
}
