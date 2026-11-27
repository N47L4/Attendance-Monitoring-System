package com.attendance.backend;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final JdbcTemplate jdbcTemplate;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            SessionAuthenticationStrategy sessionAuthenticationStrategy,
            JdbcTemplate jdbcTemplate
    ) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/csrf")
    public CsrfToken csrfToken(CsrfToken csrfToken) {
        return csrfToken;
    }

    @GetMapping("/me")
    public LoginResponse currentUser(Authentication authentication) {
        return loginResponse(authentication);
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        sessionAuthenticationStrategy.onAuthentication(authentication, servletRequest, servletResponse);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);

        return loginResponse(authentication);
    }

    private LoginResponse loginResponse(Authentication authentication) {
        String authority = authentication.getAuthorities().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Authenticated account has no authority."))
                .getAuthority();
        if (!"ROLE_STUDENT".equals(authority)) {
            return jdbcTemplate.query(
                    "SELECT full_name, must_change_password FROM `admin` WHERE username = ?",
                    resultSet -> {
                        if (!resultSet.next()) {
                            throw new IllegalStateException("Authenticated admin account no longer exists.");
                        }
                        return new LoginResponse(
                                authentication.getName(),
                                authority,
                                null,
                                resultSet.getString("full_name"),
                                resultSet.getBoolean("must_change_password")
                        );
                    },
                    authentication.getName()
            );
        }

        return jdbcTemplate.query(
                "SELECT student_id, full_name, must_change_password FROM student WHERE username = ?",
                resultSet -> {
                    if (!resultSet.next()) {
                        throw new IllegalStateException("Authenticated student account no longer exists.");
                    }
                    return new LoginResponse(
                            authentication.getName(),
                            authority,
                            resultSet.getString("student_id"),
                            resultSet.getString("full_name"),
                            resultSet.getBoolean("must_change_password")
                    );
                },
                authentication.getName()
        );
    }
}
