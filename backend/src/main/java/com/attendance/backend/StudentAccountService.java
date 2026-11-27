package com.attendance.backend;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentAccountService {
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public StudentAccountService(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public StudentAccountResponse createAccount(CreateStudentAccountRequest request) {
        String studentId = request.studentId().trim();
        String username = request.username().trim();
        String fullName = request.fullName().trim();
        String grade = request.grade().trim();
        String track = request.track().trim();
        String section = request.section().trim();
        int passwordLength = request.initialPassword().getBytes(StandardCharsets.UTF_8).length;

        if (studentId.isEmpty() || username.isEmpty() || fullName.isEmpty()
                || grade.isEmpty() || track.isEmpty() || section.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Student ID, username, name, grade, track, and section are required."
            );
        }
        if (passwordLength < 8 || passwordLength > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Initial password must be between 8 and 72 UTF-8 bytes."
            );
        }

        Integer studentIdCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student WHERE student_id = ?",
                Integer.class,
                studentId
        );
        if (studentIdCount == null) {
            throw new IllegalStateException("Could not check whether the student ID already exists.");
        }
        if (studentIdCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That student ID already exists.");
        }

        Integer usernameCount = jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM student WHERE username = ?) "
                        + "+ (SELECT COUNT(*) FROM `admin` WHERE username = ?)",
                Integer.class,
                username,
                username
        );
        if (usernameCount == null) {
            throw new IllegalStateException("Could not check whether the username already exists.");
        }
        if (usernameCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already in use.");
        }

        Integer crossIdentifierCount = jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM student WHERE username = ? OR student_id = ?) "
                        + "+ (SELECT COUNT(*) FROM `admin` WHERE username = ?)",
                Integer.class,
                studentId,
                username,
                studentId
        );
        if (crossIdentifierCount == null) {
            throw new IllegalStateException("Could not check whether the student ID conflicts with another username.");
        }
        if (crossIdentifierCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The student ID and username must not match another account identifier."
            );
        }

        jdbcTemplate.update(
                "INSERT INTO student "
                        + "(student_id, username, password_hash, full_name, grade, track, section, "
                        + "must_change_password, account_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                studentId,
                username,
                passwordEncoder.encode(request.initialPassword()),
                fullName,
                grade,
                track,
                section,
                true,
                "active"
        );

        return new StudentAccountResponse(studentId, username, fullName, grade, track, section, true);
    }

    @Transactional
    public List<TemporaryStudentCredential> createAccounts(BulkCreateStudentAccountsRequest request) {
        List<TemporaryStudentCredential> credentials = new ArrayList<>();
        Set<String> generatedPasswords = new HashSet<>();
        for (StudentAccountImportRow student : request.students()) {
            String temporaryPassword;
            do {
                temporaryPassword = TemporaryPasswordGenerator.generate();
            } while (!generatedPasswords.add(temporaryPassword));

            CreateStudentAccountRequest createRequest = new CreateStudentAccountRequest(
                    student.studentId(),
                    student.username(),
                    temporaryPassword,
                    student.fullName(),
                    student.grade(),
                    student.track(),
                    student.section()
            );
            StudentAccountResponse account = createAccount(createRequest);
            credentials.add(new TemporaryStudentCredential(
                    account.studentId(),
                    account.username(),
                    account.fullName(),
                    temporaryPassword
            ));
        }
        return credentials;
    }

    public StudentAccountResponse getStudentAccount(String username) {
        List<StudentAccountResponse> accounts = jdbcTemplate.query(
                "SELECT student_id, username, full_name, grade, track, section, must_change_password "
                        + "FROM student WHERE username = ?",
                (resultSet, rowNumber) -> new StudentAccountResponse(
                        resultSet.getString("student_id"),
                        resultSet.getString("username"),
                        resultSet.getString("full_name"),
                        resultSet.getString("grade"),
                        resultSet.getString("track"),
                        resultSet.getString("section"),
                        resultSet.getBoolean("must_change_password")
                ),
                username
        );
        if (accounts.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }
        return accounts.get(0);
    }

    @Transactional
    public StudentAccountResponse updateOwnAccount(String username, UpdateStudentAccountRequest request) {
        String fullName = request.fullName().trim();
        String currentPassword = request.currentPassword();
        String newPassword = request.newPassword();
        if (fullName.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Full name is required.");
        }
        int currentPasswordLength = currentPassword.getBytes(StandardCharsets.UTF_8).length;
        if (currentPasswordLength < 8 || currentPasswordLength > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is invalid.");
        }

        List<StudentPasswordState> accounts = jdbcTemplate.query(
                "SELECT password_hash, must_change_password FROM student WHERE username = ?",
                (resultSet, rowNumber) -> new StudentPasswordState(
                        resultSet.getString("password_hash"),
                        resultSet.getBoolean("must_change_password")
                ),
                username
        );
        if (accounts.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account was not found.");
        }

        StudentPasswordState account = accounts.get(0);
        if (!passwordEncoder.matches(currentPassword, account.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect.");
        }

        boolean changesPassword = newPassword != null && !newPassword.isBlank();
        if (account.mustChangePassword() && !changesPassword) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose a new password before continuing."
            );
        }
        if (changesPassword) {
            int newPasswordLength = newPassword.getBytes(StandardCharsets.UTF_8).length;
            if (newPasswordLength < 8 || newPasswordLength > 72) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "New password must be between 8 and 72 UTF-8 bytes."
                );
            }
            if (passwordEncoder.matches(newPassword, account.passwordHash())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Choose a new password different from your current password."
                );
            }
            jdbcTemplate.update(
                    "UPDATE student SET full_name = ?, password_hash = ?, must_change_password = FALSE "
                            + "WHERE username = ?",
                    fullName,
                    passwordEncoder.encode(newPassword),
                    username
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE student SET full_name = ? WHERE username = ?",
                    fullName,
                    username
            );
        }

        return getStudentAccount(username);
    }

    private record StudentPasswordState(String passwordHash, boolean mustChangePassword) {
    }
}
