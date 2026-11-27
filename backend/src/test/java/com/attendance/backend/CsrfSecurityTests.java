package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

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

        assertNotNull(csrfCookie);

        mockMvc.perform(post("/api/auth/login")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue()))
                .andExpect(status().isUnauthorized());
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
