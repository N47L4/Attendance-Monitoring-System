package com.attendance.backend;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class MasterAdminBootstrap implements ApplicationRunner {
    private static final String USERNAME_KEY = "BOOTSTRAP_MASTER_ADMIN_USERNAME";
    private static final String FULL_NAME_KEY = "BOOTSTRAP_MASTER_ADMIN_FULL_NAME";
    private static final String PASSWORD_KEY = "BOOTSTRAP_MASTER_ADMIN_PASSWORD";
    private static final System.Logger LOGGER = System.getLogger(MasterAdminBootstrap.class.getName());

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public MasterAdminBootstrap(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!args.containsOption("bootstrap-master-admin")) {
            return;
        }

        String username = environment.getProperty(USERNAME_KEY);
        String fullName = environment.getProperty(FULL_NAME_KEY);
        String password = environment.getProperty(PASSWORD_KEY);
        username = username == null ? null : username.trim();
        fullName = fullName == null ? null : fullName.trim();
        List<String> values = List.of(
                username == null ? "" : username,
                fullName == null ? "" : fullName,
                password == null ? "" : password
        );

        if (values.stream().anyMatch(String::isBlank)) {
            throw new IllegalStateException(
                    "Set all three bootstrap environment variables: username, full name, and password."
            );
        }
        if (username.length() > 50 || fullName.length() > 100) {
            throw new IllegalStateException("Bootstrap username or full name exceeds the database column limit.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Choose a bootstrap password between 8 and 72 UTF-8 bytes.");
        }

        Integer adminCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `admin`", Integer.class);
        if (adminCount == null) {
            throw new IllegalStateException("Could not determine whether the admin table is empty.");
        }
        if (adminCount > 0) {
            LOGGER.log(System.Logger.Level.INFO, "Master-admin bootstrap skipped because an admin account already exists.");
            return;
        }

        Integer studentUsernameCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student WHERE username = ?",
                Integer.class,
                username
        );
        if (studentUsernameCount == null) {
            throw new IllegalStateException("Could not check whether the username is already in use.");
        }
        if (studentUsernameCount > 0) {
            throw new IllegalStateException("That username is already assigned to a student.");
        }

        jdbcTemplate.update(
                "INSERT INTO `admin` (username, password_hash, full_name, position, account_status) "
                        + "VALUES (?, ?, ?, ?, ?)",
                username,
                passwordEncoder.encode(password),
                fullName,
                "master_admin",
                "active"
        );
        LOGGER.log(System.Logger.Level.INFO, "Initial master-admin account created.");
    }
}
