package com.attendance.backend;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final JdbcTemplate jdbcTemplate;

    public DatabaseUserDetailsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        List<UserDetails> users = jdbcTemplate.query(
                "SELECT username, password_hash, account_status, 'ROLE_STUDENT' AS authority "
                        + "FROM student WHERE username = ? OR student_id = ? "
                        + "UNION ALL "
                        + "SELECT username, password_hash, account_status, "
                        + "CONCAT('ROLE_', UPPER(position)) AS authority "
                        + "FROM `admin` WHERE username = ?",
                (resultSet, rowNumber) -> User.withUsername(resultSet.getString("username"))
                        .password(resultSet.getString("password_hash"))
                        .authorities(resultSet.getString("authority"))
                        .disabled(!"active".equals(resultSet.getString("account_status")))
                        .build(),
                username,
                username,
                username
        );

        if (users.size() != 1) {
            throw new UsernameNotFoundException("Invalid username or password.");
        }
        return users.get(0);
    }
}
