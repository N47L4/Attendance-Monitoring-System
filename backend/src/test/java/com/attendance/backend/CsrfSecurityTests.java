package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = CsrfSecurityTests.CsrfProbeController.class)
@Import({
        SecurityConfiguration.class,
        CsrfSecurityTests.TestConfig.class,
        CsrfSecurityTests.CsrfProbeController.class
})
@TestPropertySource(properties = "app.frontend-origin=http://localhost:5500")
class CsrfSecurityTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void acceptsCookieCsrfTokenForMutation() throws Exception {
        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        String csrfBody = csrfResult.getResponse().getContentAsString();

        assertNotNull(csrfCookie);

        mockMvc.perform(post("/api/auth/login")
                        .cookie(csrfCookie)
                        .header(jsonField(csrfBody, "headerName"), jsonField(csrfBody, "token")))
                .andExpect(status().isUnauthorized());
    }

    private String jsonField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(json);
        assertTrue(matcher.find(), "Missing JSON field: " + field);
        return matcher.group(1);
    }

    @TestConfiguration
    @EnableWebSecurity
    static class TestConfig {
        @Bean
        UserDetailsService userDetailsService() {
            return username -> {
                throw new org.springframework.security.core.userdetails.UsernameNotFoundException(username);
            };
        }

        @Bean
        PasswordEncoder passwordEncoder() {
            return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        }
    }

    @RestController
    public static class CsrfProbeController {
        @GetMapping("/api/auth/csrf")
        public CsrfToken csrfToken(CsrfToken csrfToken) {
            return csrfToken;
        }

        @PostMapping("/api/auth/login")
        public ResponseEntity<Void> login() {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }
}
