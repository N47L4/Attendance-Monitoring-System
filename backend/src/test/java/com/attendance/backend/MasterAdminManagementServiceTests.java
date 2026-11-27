package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class MasterAdminManagementServiceTests {
    @Test
    void subjectManagementListExcludesArchivedSubjects() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(0);
        MasterAdminManagementService service =
                new MasterAdminManagementService(jdbcTemplate, new BCryptPasswordEncoder());

        service.listSubjects();

        assertTrue(jdbcTemplate.subjectListQuery.contains("WHERE is_archived = 0"));
    }

    @Test
    void archivesSubjectWithEnrollmentHistoryWithoutDeletingIt() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(2);
        MasterAdminManagementService service =
                new MasterAdminManagementService(jdbcTemplate, new BCryptPasswordEncoder());

        service.archiveSubject(12);

        assertTrue(jdbcTemplate.archiveCalled);
        assertFalse(jdbcTemplate.deleteCalled);
    }

    @Test
    void restoresArchivedSubject() {
        StubJdbcTemplate jdbcTemplate = new StubJdbcTemplate(0);
        MasterAdminManagementService service =
                new MasterAdminManagementService(jdbcTemplate, new BCryptPasswordEncoder());

        service.restoreSubject(12);

        assertTrue(jdbcTemplate.restoreCalled);
    }

    private static final class StubJdbcTemplate extends JdbcTemplate {
        private final int enrollmentCount;
        private boolean archiveCalled;
        private boolean restoreCalled;
        private boolean deleteCalled;
        private String subjectListQuery = "";

        private StubJdbcTemplate(int enrollmentCount) {
            this.enrollmentCount = enrollmentCount;
        }

        @Override
        public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
            if (sql.startsWith("SELECT subject_id FROM subject")) {
                return requiredType.cast(args[0]);
            }
            if (sql.startsWith("SELECT COUNT(*) FROM student_subject_enrollment")) {
                return requiredType.cast(enrollmentCount);
            }
            throw new AssertionError("Unexpected query: " + sql);
        }

        @Override
        public int update(String sql, Object... args) {
            if ("UPDATE subject SET is_archived = ? WHERE subject_id = ?".equals(sql)) {
                if (Boolean.TRUE.equals(args[0])) {
                    archiveCalled = true;
                } else {
                    restoreCalled = true;
                }
                return 1;
            }
            if (sql.startsWith("DELETE FROM subject")) {
                deleteCalled = true;
                return 1;
            }
            throw new AssertionError("Unexpected update: " + sql);
        }

        @Override
        public <T> List<T> query(String sql, RowMapper<T> rowMapper) {
            if (sql.startsWith("SELECT subject_id, subject_name, grade, track, section FROM subject")) {
                subjectListQuery = sql;
                return List.of();
            }
            throw new AssertionError("Unexpected query: " + sql);
        }
    }
}
