package com.attendance.backend;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MasterAdminManagementService {
    private static final Set<String> ADMIN_POSITIONS = Set.of(
            "admissions",
            "professor",
            "head_department"
    );
    private static final Set<String> ACCOUNT_STATUSES = Set.of("active", "disabled");

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public MasterAdminManagementService(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<ManagedStudentAccount> listStudents() {
        return jdbcTemplate.query(
                "SELECT student_id, username, full_name, grade, track, section, account_status "
                        + "FROM student ORDER BY full_name, student_id",
                (resultSet, rowNumber) -> new ManagedStudentAccount(
                        resultSet.getString("student_id"),
                        resultSet.getString("username"),
                        resultSet.getString("full_name"),
                        resultSet.getString("grade"),
                        resultSet.getString("track"),
                        resultSet.getString("section"),
                        resultSet.getString("account_status")
                )
        );
    }

    @Transactional(readOnly = true)
    public List<ManagedAdminAccount> listAdmins() {
        return jdbcTemplate.query(
                "SELECT admin_id, username, full_name, position, account_status FROM `admin` "
                        + "WHERE position <> 'master_admin' ORDER BY full_name, username",
                (resultSet, rowNumber) -> new ManagedAdminAccount(
                        resultSet.getInt("admin_id"),
                        resultSet.getString("username"),
                        resultSet.getString("full_name"),
                        resultSet.getString("position"),
                        resultSet.getString("account_status")
                )
        );
    }

    @Transactional
    public TemporaryAccountPassword createAdminAccount(CreateAdminAccountRequest request) {
        String username = request.username().trim();
        String fullName = request.fullName().trim();
        String position = request.position().trim();
        if (username.isEmpty() || fullName.isEmpty() || !ADMIN_POSITIONS.contains(position)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide valid ordinary admin account details.");
        }
        ensureUsernameAvailable(username);

        String temporaryPassword = TemporaryPasswordGenerator.generate();
        jdbcTemplate.update(
                "INSERT INTO `admin` "
                        + "(username, password_hash, full_name, position, account_status, must_change_password) "
                        + "VALUES (?, ?, ?, ?, 'active', TRUE)",
                username,
                passwordEncoder.encode(temporaryPassword),
                fullName,
                position
        );
        return new TemporaryAccountPassword("admin", username, username, fullName, temporaryPassword);
    }

    @Transactional
    public TemporaryAccountPassword resetStudentPassword(String studentId) {
        String normalizedStudentId = studentId.trim();
        List<String> usernames = jdbcTemplate.query(
                "SELECT username FROM student WHERE student_id = ?",
                (resultSet, rowNumber) -> resultSet.getString("username"),
                normalizedStudentId
        );
        if (usernames.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }

        String temporaryPassword = TemporaryPasswordGenerator.generate();
        jdbcTemplate.update(
                "UPDATE student SET password_hash = ?, must_change_password = TRUE WHERE student_id = ?",
                passwordEncoder.encode(temporaryPassword),
                normalizedStudentId
        );
        return new TemporaryAccountPassword(
                "student",
                normalizedStudentId,
                usernames.get(0),
                getStudentName(normalizedStudentId),
                temporaryPassword
        );
    }

    @Transactional
    public TemporaryAccountPassword resetAdminPassword(int adminId) {
        List<ManagedAdminAccount> admins = jdbcTemplate.query(
                "SELECT admin_id, username, full_name, position, account_status FROM `admin` "
                        + "WHERE admin_id = ? AND position <> 'master_admin'",
                (resultSet, rowNumber) -> new ManagedAdminAccount(
                        resultSet.getInt("admin_id"),
                        resultSet.getString("username"),
                        resultSet.getString("full_name"),
                        resultSet.getString("position"),
                        resultSet.getString("account_status")
                ),
                adminId
        );
        if (admins.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordinary admin account was not found.");
        }

        ManagedAdminAccount admin = admins.get(0);
        String temporaryPassword = TemporaryPasswordGenerator.generate();
        jdbcTemplate.update(
                "UPDATE `admin` SET password_hash = ?, must_change_password = TRUE "
                        + "WHERE admin_id = ? AND position <> 'master_admin'",
                passwordEncoder.encode(temporaryPassword),
                adminId
        );
        return new TemporaryAccountPassword(
                "admin",
                Integer.toString(adminId),
                admin.username(),
                admin.fullName(),
                temporaryPassword
        );
    }

    @Transactional
    public void updateStudentStatus(String studentId, AccountStatusRequest request) {
        String status = validateStatus(request.accountStatus());
        Integer accountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student WHERE student_id = ?",
                Integer.class,
                studentId.trim()
        );
        if (accountCount == null) {
            throw new IllegalStateException("Could not check whether the student account exists.");
        }
        if (accountCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }
        jdbcTemplate.update(
                "UPDATE student SET account_status = ? WHERE student_id = ?",
                status,
                studentId.trim()
        );
    }

    @Transactional
    public void updateAdminStatus(int adminId, AccountStatusRequest request) {
        String status = validateStatus(request.accountStatus());
        Integer accountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `admin` WHERE admin_id = ? AND position <> 'master_admin'",
                Integer.class,
                adminId
        );
        if (accountCount == null) {
            throw new IllegalStateException("Could not check whether the ordinary admin account exists.");
        }
        if (accountCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordinary admin account was not found.");
        }
        jdbcTemplate.update(
                "UPDATE `admin` SET account_status = ? "
                        + "WHERE admin_id = ? AND position <> 'master_admin'",
                status,
                adminId
        );
    }

    @Transactional(readOnly = true)
    public List<SubjectSummary> listSubjects() {
        return jdbcTemplate.query(
                "SELECT subject_id, subject_name, grade, track, section FROM subject "
                        + "WHERE is_archived = 0 "
                        + "ORDER BY grade, track, section, subject_name",
                (resultSet, rowNumber) -> mapSubject(resultSet)
        );
    }

    @Transactional(readOnly = true)
    public List<SubjectSummary> listArchivedSubjects() {
        return jdbcTemplate.query(
                "SELECT subject_id, subject_name, grade, track, section FROM subject "
                        + "WHERE is_archived = 1 "
                        + "ORDER BY grade, track, section, subject_name",
                (resultSet, rowNumber) -> mapSubject(resultSet)
        );
    }

    @Transactional
    public void archiveSubject(int subjectId) {
        setSubjectArchived(subjectId, true);
    }

    @Transactional
    public void restoreSubject(int subjectId) {
        setSubjectArchived(subjectId, false);
    }

    private void setSubjectArchived(int subjectId, boolean archived) {
        if (subjectId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject ID must be positive.");
        }

        try {
            jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM subject WHERE subject_id = ? FOR UPDATE",
                    Integer.class,
                    subjectId
            );
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject was not found.");
        }

        jdbcTemplate.update(
                "UPDATE subject SET is_archived = ? WHERE subject_id = ?",
                archived,
                subjectId
        );
    }

    @Transactional
    public SubjectSummary createSubject(CreateSubjectRequest request) {
        String subjectName = request.subjectName().trim();
        String grade = normalizeSubjectDetail(request.grade());
        String track = normalizeSubjectDetail(request.track());
        String section = normalizeSubjectDetail(request.section());
        Integer existingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM subject "
                        + "WHERE subject_name = ? AND COALESCE(grade, '') = ? "
                        + "AND COALESCE(track, '') = ? AND COALESCE(section, '') = ?",
                Integer.class,
                subjectName,
                grade,
                track,
                section
        );
        if (existingCount == null) {
            throw new IllegalStateException("Could not check whether the subject offering already exists.");
        }
        if (existingCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "That subject with the same class details already exists."
            );
        }

        jdbcTemplate.update(
                "INSERT INTO subject (subject_name, grade, track, section) VALUES (?, ?, ?, ?)",
                subjectName,
                grade,
                track,
                section
        );
        Integer subjectId = jdbcTemplate.queryForObject(
                "SELECT subject_id FROM subject "
                        + "WHERE subject_name = ? AND COALESCE(grade, '') = ? "
                        + "AND COALESCE(track, '') = ? AND COALESCE(section, '') = ?",
                Integer.class,
                subjectName,
                grade,
                track,
                section
        );
        if (subjectId == null) {
            throw new IllegalStateException("The subject was created but could not be retrieved.");
        }
        return new SubjectSummary(subjectId, subjectName, grade, track, section);
    }

    @Transactional(readOnly = true)
    public List<SubjectSummary> getStudentSubjects(String studentId) {
        String normalizedStudentId = studentId.trim();
        ensureStudentExists(normalizedStudentId);
        return jdbcTemplate.query(
                "SELECT s.subject_id, s.subject_name, s.grade, s.track, s.section "
                        + "FROM student_subject_enrollment e "
                        + "JOIN subject s ON s.subject_id = e.subject_id "
                        + "WHERE e.student_id = ? AND s.is_archived = 0 "
                        + "AND e.start_date <= CURRENT_DATE "
                        + "AND (e.end_date IS NULL OR e.end_date > CURRENT_DATE) "
                        + "ORDER BY s.grade, s.track, s.section, s.subject_name",
                (resultSet, rowNumber) -> mapSubject(resultSet),
                normalizedStudentId
        );
    }

    @Transactional
    public List<SubjectSummary> replaceStudentSubjects(
            String studentId,
            StudentSubjectEnrollmentRequest request
    ) {
        String normalizedStudentId = studentId.trim();
        List<String> matchingStudents = jdbcTemplate.query(
                "SELECT student_id FROM student WHERE student_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getString("student_id"),
                normalizedStudentId
        );
        if (matchingStudents.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }

        List<Integer> requestedIds = request.subjectIds();
        Set<Integer> requestedSet = new HashSet<>(requestedIds);
        if (requestedSet.size() != requestedIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The subject list contains duplicates.");
        }
        ensureSubjectsExist(requestedSet);

        Set<Integer> currentIds = new HashSet<>(jdbcTemplate.query(
                "SELECT subject_id FROM student_subject_enrollment "
                        + "WHERE student_id = ? AND start_date <= CURRENT_DATE "
                        + "AND (end_date IS NULL OR end_date > CURRENT_DATE)",
                (resultSet, rowNumber) -> resultSet.getInt("subject_id"),
                normalizedStudentId
        ));

        for (Integer currentId : currentIds) {
            if (!requestedSet.contains(currentId)) {
                jdbcTemplate.update(
                        "UPDATE student_subject_enrollment SET end_date = CURRENT_DATE "
                                + "WHERE student_id = ? AND subject_id = ? "
                                + "AND start_date <= CURRENT_DATE "
                                + "AND (end_date IS NULL OR end_date > CURRENT_DATE)",
                        normalizedStudentId,
                        currentId
                );
            }
        }
        for (Integer requestedId : requestedSet) {
            if (!currentIds.contains(requestedId)) {
                jdbcTemplate.update(
                        "INSERT INTO student_subject_enrollment "
                                + "(student_id, subject_id, start_date, end_date) "
                                + "VALUES (?, ?, CURRENT_DATE, NULL)",
                        normalizedStudentId,
                        requestedId
                );
            }
        }
        return getStudentSubjects(normalizedStudentId);
    }

    @Transactional
    public void changeOwnPassword(String username, ChangeAdminPasswordRequest request) {
        String currentPassword = request.currentPassword();
        String newPassword = request.newPassword();
        int currentPasswordBytes = currentPassword.getBytes(StandardCharsets.UTF_8).length;
        int newPasswordBytes = newPassword.getBytes(StandardCharsets.UTF_8).length;
        if (currentPasswordBytes < 8 || currentPasswordBytes > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is invalid.");
        }
        if (newPasswordBytes < 8 || newPasswordBytes > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be between 8 and 72 UTF-8 bytes."
            );
        }
        List<AdminPasswordState> accounts = jdbcTemplate.query(
                "SELECT password_hash, account_status FROM `admin` WHERE username = ?",
                (resultSet, rowNumber) -> new AdminPasswordState(
                        resultSet.getString("password_hash"),
                        resultSet.getString("account_status")
                ),
                username
        );
        if (accounts.size() != 1 || !"active".equals(accounts.get(0).accountStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active admin account was not found.");
        }
        AdminPasswordState account = accounts.get(0);
        if (!passwordEncoder.matches(currentPassword, account.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect.");
        }
        if (passwordEncoder.matches(newPassword, account.passwordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose a new password different from your current password."
            );
        }
        jdbcTemplate.update(
                "UPDATE `admin` SET password_hash = ?, must_change_password = FALSE WHERE username = ?",
                passwordEncoder.encode(newPassword),
                username
        );
    }

    private String getStudentName(String studentId) {
        return jdbcTemplate.queryForObject(
                "SELECT full_name FROM student WHERE student_id = ?",
                String.class,
                studentId
        );
    }

    private void ensureUsernameAvailable(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM student WHERE username = ? OR student_id = ?) "
                        + "+ (SELECT COUNT(*) FROM `admin` WHERE username = ?)",
                Integer.class,
                username,
                username,
                username
        );
        if (count == null) {
            throw new IllegalStateException("Could not check whether the admin username is available.");
        }
        if (count > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already in use.");
        }
    }

    private void ensureStudentExists(String studentId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student WHERE student_id = ?",
                Integer.class,
                studentId
        );
        if (count == null) {
            throw new IllegalStateException("Could not check whether the student account exists.");
        }
        if (count == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }
    }

    private void ensureSubjectsExist(Set<Integer> subjectIds) {
        if (subjectIds.isEmpty()) {
            return;
        }
        List<Integer> ids = new ArrayList<>(subjectIds);
        String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        List<Integer> foundIds = jdbcTemplate.query(
                "SELECT subject_id FROM subject WHERE is_archived = 0 AND subject_id IN ("
                        + placeholders + ") FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("subject_id"),
                ids.toArray()
        );
        if (foundIds.size() != subjectIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more selected subjects do not exist.");
        }
    }

    private String validateStatus(String status) {
        if (status == null || !ACCOUNT_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account status must be active or disabled.");
        }
        return status;
    }

    private SubjectSummary mapSubject(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        return new SubjectSummary(
                resultSet.getInt("subject_id"),
                resultSet.getString("subject_name"),
                resultSet.getString("grade"),
                resultSet.getString("track"),
                resultSet.getString("section")
        );
    }

    private String normalizeSubjectDetail(String value) {
        return value == null ? "" : value.trim();
    }

    private record AdminPasswordState(String passwordHash, String accountStatus) {
    }
}
