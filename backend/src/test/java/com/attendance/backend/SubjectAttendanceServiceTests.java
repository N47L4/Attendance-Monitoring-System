package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

class SubjectAttendanceServiceTests {
    @Test
    void attendanceSubjectListExcludesArchivedSubjects() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);

        service.listSubjects();

        assertTrue(jdbcTemplate.subjectsQuery.contains("WHERE is_archived = 0"));
    }

    @Test
    void rosterQueryUsesTheSelectedSubjectAndEnrollmentDateWindow() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        LocalDate date = LocalDate.of(2026, 11, 22);

        service.getSubjectAttendance(7, date);

        assertTrue(jdbcTemplate.rosterQuery.contains("COALESCE(a.status, 'Absent') AS attendance_status"));
        assertTrue(jdbcTemplate.rosterQuery.contains(
                "LEFT JOIN subject_attendance a ON a.enrollment_id = e.enrollment_id"
        ));
        assertTrue(jdbcTemplate.rosterQuery.contains("WHERE e.subject_id = ? AND e.start_date <= ?"));
        assertTrue(jdbcTemplate.rosterQuery.contains("(e.end_date IS NULL OR e.end_date > ?)"));
        assertEquals(4, jdbcTemplate.rosterArguments.length);
        assertEquals(Date.valueOf(date), jdbcTemplate.rosterArguments[0]);
        assertEquals(7, jdbcTemplate.rosterArguments[1]);
        assertEquals(Date.valueOf(date), jdbcTemplate.rosterArguments[2]);
        assertEquals(Date.valueOf(date), jdbcTemplate.rosterArguments[3]);
    }

    @Test
    void savesAttendanceAgainstTheSelectedSubjectAndDate() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        LocalDate date = LocalDate.of(2026, 11, 22);

        service.saveSubjectAttendance(new SaveSubjectAttendanceRequest(
                7,
                date,
                List.of(new SaveSubjectAttendanceRequest.Entry("S101", "Late"))
        ));

        assertEquals(1, jdbcTemplate.savedRows.size());
        Object[] savedRow = jdbcTemplate.savedRows.get(0);
        assertEquals(42L, savedRow[0]);
        assertEquals(java.sql.Date.valueOf(date), savedRow[1]);
        assertEquals("Late", savedRow[2]);
        assertEquals("Late", savedRow[3]);
        assertTrue(jdbcTemplate.savedSql.startsWith(
                "INSERT INTO subject_attendance (enrollment_id, attendance_date, status)"
        ));
        assertTrue(jdbcTemplate.savedSql.contains("ON DUPLICATE KEY UPDATE status = ?"));
        assertTrue(jdbcTemplate.enrollmentQuery.endsWith("FOR UPDATE"));
        assertEquals("S101", jdbcTemplate.enrollmentQueryArguments[0]);
        assertEquals(7, jdbcTemplate.enrollmentQueryArguments[1]);
        assertEquals(Date.valueOf(date), jdbcTemplate.enrollmentQueryArguments[2]);
        assertEquals(Date.valueOf(date), jdbcTemplate.enrollmentQueryArguments[3]);
    }

    @Test
    void rejectsAttendanceForAStudentNotEnrolledInTheSubjectOnThatDate() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(0);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        SaveSubjectAttendanceRequest request = new SaveSubjectAttendanceRequest(
                7,
                LocalDate.of(2026, 11, 22),
                List.of(new SaveSubjectAttendanceRequest.Entry("S101", "Present"))
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.saveSubjectAttendance(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(jdbcTemplate.savedRows.isEmpty());
    }

    @Test
    void rejectsAttendanceRosterForArchivedSubject() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1, 0);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getSubjectAttendance(7, LocalDate.of(2026, 11, 22))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertTrue(jdbcTemplate.rosterQuery.isEmpty());
    }

    @Test
    void reportQueryReturnsSavedAttendanceWithinTheSelectedDateRange() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        LocalDate fromDate = LocalDate.of(2026, 11, 1);
        LocalDate toDate = LocalDate.of(2026, 11, 30);

        service.getSubjectAttendanceReport(7, fromDate, toDate);

        assertTrue(jdbcTemplate.reportQuery.contains("e.subject_id = ?"));
        assertTrue(jdbcTemplate.reportQuery.contains("a.attendance_date BETWEEN ? AND ?"));
        assertTrue(jdbcTemplate.reportQuery.contains("ORDER BY s.full_name, s.student_id, a.attendance_date"));
        assertEquals(7, jdbcTemplate.reportArguments[0]);
        assertEquals(Date.valueOf(fromDate), jdbcTemplate.reportArguments[1]);
        assertEquals(Date.valueOf(toDate), jdbcTemplate.reportArguments[2]);
    }

    @Test
    void studentHistoryResolvesSubjectThroughEnrollment() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);

        service.getStudentAttendanceHistory("student-user");

        assertTrue(jdbcTemplate.historyQuery.contains(
                "JOIN student_subject_enrollment e ON e.enrollment_id = a.enrollment_id"
        ));
        assertTrue(jdbcTemplate.historyQuery.contains("WHERE st.username = ?"));
    }

    @Test
    void rejectsReportDateRangeWithStartAfterEnd() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getSubjectAttendanceReport(
                        7,
                        LocalDate.of(2026, 11, 30),
                        LocalDate.of(2026, 11, 1)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(jdbcTemplate.reportQuery.isEmpty());
    }

    @Test
    void rejectsUnsupportedAttendanceStatuses() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        SaveSubjectAttendanceRequest request = new SaveSubjectAttendanceRequest(
                7,
                LocalDate.of(2026, 11, 22),
                List.of(new SaveSubjectAttendanceRequest.Entry("S101", "Excused"))
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.saveSubjectAttendance(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(jdbcTemplate.savedRows.isEmpty());
    }

    @Test
    void rejectsDuplicateStudentEntriesBeforeWriting() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(1);
        SubjectAttendanceService service = new SubjectAttendanceService(jdbcTemplate);
        SaveSubjectAttendanceRequest request = new SaveSubjectAttendanceRequest(
                7,
                LocalDate.of(2026, 11, 22),
                List.of(
                        new SaveSubjectAttendanceRequest.Entry("S101", "Present"),
                        new SaveSubjectAttendanceRequest.Entry("S101", "Absent")
                )
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.saveSubjectAttendance(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(jdbcTemplate.savedRows.isEmpty());
    }

    private static final class StubJdbcTemplate extends JdbcTemplate {
        private final int enrollmentCount;
        private final int activeSubjectCount;
        private final List<Object[]> savedRows = new ArrayList<>();
        private String savedSql = "";
        private String subjectsQuery = "";
        private String rosterQuery = "";
        private Object[] rosterArguments = new Object[0];
        private String reportQuery = "";
        private Object[] reportArguments = new Object[0];
        private String historyQuery = "";
        private String enrollmentQuery = "";
        private Object[] enrollmentQueryArguments = new Object[0];

        private StubJdbcTemplate(int enrollmentCount) {
            this(enrollmentCount, 1);
        }

        private StubJdbcTemplate(int enrollmentCount, int activeSubjectCount) {
            this.enrollmentCount = enrollmentCount;
            this.activeSubjectCount = activeSubjectCount;
        }

        @Override
        public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
            if (sql.startsWith("SELECT subject_id FROM subject")) {
                if (activeSubjectCount == 0) {
                    throw new EmptyResultDataAccessException(1);
                }
                return requiredType.cast(args[0]);
            }
            if (sql.startsWith("SELECT COUNT(*) FROM subject")) {
                return requiredType.cast(activeSubjectCount);
            }
            if (sql.startsWith("SELECT enrollment_id FROM student_subject_enrollment")) {
                enrollmentQuery = sql;
                enrollmentQueryArguments = args;
                if (enrollmentCount == 0) {
                    throw new EmptyResultDataAccessException(1);
                }
                return requiredType.cast(42L);
            }
            throw new AssertionError("Unexpected query: " + sql);
        }

        @Override
        public <T> List<T> query(String sql, RowMapper<T> rowMapper) {
            if (sql.startsWith("SELECT subject_id, subject_name, grade, track, section FROM subject")) {
                subjectsQuery = sql;
                return List.of();
            }
            throw new AssertionError("Unexpected query: " + sql);
        }

        @Override
        public <T> List<T> query(String sql, RowMapper<T> rowMapper, Object... args) {
            if (sql.startsWith("SELECT a.attendance_date, e.subject_id")) {
                historyQuery = sql;
                return List.of();
            }
            if (sql.startsWith("SELECT a.attendance_date, s.student_id")) {
                reportQuery = sql;
                reportArguments = args;
                return List.of();
            }
            if (sql.startsWith("SELECT s.student_id, s.full_name")) {
                rosterQuery = sql;
                rosterArguments = args;
                return List.of();
            }
            throw new AssertionError("Unexpected query: " + sql);
        }

        @Override
        public int update(String sql, Object... args) {
            if (!sql.startsWith("INSERT INTO subject_attendance")) {
                throw new AssertionError("Unexpected update: " + sql);
            }
            savedSql = sql;
            savedRows.add(args);
            return 1;
        }
    }
}
