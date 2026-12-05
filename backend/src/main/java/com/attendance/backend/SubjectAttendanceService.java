package com.attendance.backend;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SubjectAttendanceService {
    private static final Set<String> ATTENDANCE_STATUSES = Set.of(
            "Present",
            "Late",
            "Absent",
            "No Class"
    );

    private final JdbcTemplate jdbcTemplate;

    public SubjectAttendanceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<SubjectSummary> listSubjects() {
        return jdbcTemplate.query(
                "SELECT subject_id, subject_name, grade, track, section FROM subject "
                        + "WHERE is_archived = 0 "
                        + "ORDER BY grade, track, section, subject_name",
                (resultSet, rowNumber) -> new SubjectSummary(
                        resultSet.getInt("subject_id"),
                        resultSet.getString("subject_name"),
                        resultSet.getString("grade"),
                        resultSet.getString("track"),
                        resultSet.getString("section")
                )
        );
    }

    @Transactional(readOnly = true)
    public List<SubjectAttendanceEntry> getSubjectAttendance(int subjectId, LocalDate attendanceDate) {
        ensureSubjectExists(subjectId);
        if (attendanceDate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendance date is required.");
        }

        return jdbcTemplate.query(
                "SELECT s.student_id, s.full_name, s.grade, s.track, s.section, "
                        + "COALESCE(a.status, 'Absent') AS attendance_status "
                        + "FROM student_subject_enrollment e "
                        + "JOIN student s ON s.student_id = e.student_id "
                        + "LEFT JOIN subject_attendance a ON a.enrollment_id = e.enrollment_id "
                        + "AND a.attendance_date = ? "
                        + "WHERE e.subject_id = ? AND e.start_date <= ? "
                        + "AND (e.end_date IS NULL OR e.end_date > ?) "
                        + "AND (s.account_status = 'active' OR a.status IS NOT NULL) "
                        + "ORDER BY s.full_name, s.student_id",
                (resultSet, rowNumber) -> new SubjectAttendanceEntry(
                        resultSet.getString("student_id"),
                        resultSet.getString("full_name"),
                        resultSet.getString("grade"),
                        resultSet.getString("track"),
                        resultSet.getString("section"),
                        resultSet.getString("attendance_status")
                ),
                Date.valueOf(attendanceDate),
                subjectId,
                Date.valueOf(attendanceDate),
                Date.valueOf(attendanceDate)
        );
    }

    @Transactional(readOnly = true)
    public List<SubjectAttendanceReportEntry> getSubjectAttendanceReport(
            int subjectId,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        if (fromDate == null || toDate == null || fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid attendance date range is required.");
        }
        ensureSubjectExists(subjectId);

        return jdbcTemplate.query(
                "SELECT a.attendance_date, s.student_id, s.full_name, a.status "
                        + "FROM subject_attendance a "
                        + "JOIN student_subject_enrollment e ON e.enrollment_id = a.enrollment_id "
                        + "JOIN student s ON s.student_id = e.student_id "
                        + "WHERE e.subject_id = ? AND a.attendance_date BETWEEN ? AND ? "
                        + "ORDER BY s.full_name, s.student_id, a.attendance_date",
                (resultSet, rowNumber) -> new SubjectAttendanceReportEntry(
                        resultSet.getDate("attendance_date").toLocalDate(),
                        resultSet.getString("student_id"),
                        resultSet.getString("full_name"),
                        resultSet.getString("status")
                ),
                subjectId,
                Date.valueOf(fromDate),
                Date.valueOf(toDate)
        );
    }

    @Transactional
    public void saveSubjectAttendance(SaveSubjectAttendanceRequest request) {
        int subjectId = request.subjectId();
        lockSubject(subjectId);

        Set<String> seenStudentIds = new HashSet<>();
        Map<String, Long> enrollmentIds = new HashMap<>();
        for (SaveSubjectAttendanceRequest.Entry entry : request.entries()) {
            String studentId = entry.studentId().trim();
            String status = entry.status().trim();
            if (!ATTENDANCE_STATUSES.contains(status)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendance status is not supported.");
            }
            if (!seenStudentIds.add(studentId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A student appears more than once.");
            }
            enrollmentIds.put(
                    studentId,
                    getEnrollmentId(subjectId, studentId, request.attendanceDate())
            );
        }

        for (SaveSubjectAttendanceRequest.Entry entry : request.entries()) {
            String studentId = entry.studentId().trim();
            String status = entry.status().trim();
            jdbcTemplate.update(
                    "INSERT INTO subject_attendance (enrollment_id, attendance_date, status) "
                            + "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE status = ?",
                    enrollmentIds.get(studentId),
                    Date.valueOf(request.attendanceDate()),
                    status,
                    status
            );
        }
    }

    @Transactional(readOnly = true)
    public List<StudentAttendanceHistoryEntry> getStudentAttendanceHistory(String username) {
        return jdbcTemplate.query(
                "SELECT a.attendance_date, e.subject_id, s.subject_name, a.status "
                        + "FROM subject_attendance a "
                        + "JOIN student_subject_enrollment e ON e.enrollment_id = a.enrollment_id "
                        + "JOIN student st ON st.student_id = e.student_id "
                        + "JOIN subject s ON s.subject_id = e.subject_id "
                        + "WHERE st.username = ? "
                        + "ORDER BY a.attendance_date DESC, s.subject_name, e.subject_id, e.enrollment_id",
                (resultSet, rowNumber) -> new StudentAttendanceHistoryEntry(
                        resultSet.getDate("attendance_date").toLocalDate(),
                        resultSet.getInt("subject_id"),
                        resultSet.getString("subject_name"),
                        resultSet.getString("status")
                ),
                username
        );
    }

    private void ensureSubjectExists(int subjectId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM subject WHERE subject_id = ? AND is_archived = 0",
                Integer.class,
                subjectId
        );
        if (count == null || count == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject was not found.");
        }
    }

    private void lockSubject(int subjectId) {
        try {
            jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM subject WHERE subject_id = ? "
                            + "AND is_archived = 0 FOR UPDATE",
                    Integer.class,
                    subjectId
            );
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject was not found.");
        }
    }

    private long getEnrollmentId(int subjectId, String studentId, LocalDate attendanceDate) {
        try {
            return jdbcTemplate.queryForObject(
                "SELECT enrollment_id FROM student_subject_enrollment "
                        + "WHERE student_id = ? AND subject_id = ? AND start_date <= ? "
                        + "AND (end_date IS NULL OR end_date > ?) FOR UPDATE",
                Long.class,
                studentId,
                subjectId,
                Date.valueOf(attendanceDate),
                Date.valueOf(attendanceDate)
            );
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Student " + studentId + " is not enrolled in this subject on the selected date."
            );
        }
    }
}
