package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigurationTests {
    @Test
    void allowsCrossOriginStudentProfileUpdates() {
        CorsConfigurationSource source =
                new SecurityConfiguration().corsConfigurationSource("http://localhost:5500");
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/student/account");

        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertNotNull(configuration);
        assertTrue(configuration.getAllowedMethods().contains("PUT"));
    }

    @Test
    void allowsCrossOriginSubjectDeletions() {
        CorsConfigurationSource source =
                new SecurityConfiguration().corsConfigurationSource("http://localhost:5500");
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/admin/management/subjects/1");

        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertNotNull(configuration);
        assertTrue(configuration.getAllowedMethods().contains("DELETE"));
    }

    @Test
    void allowsRequestsFromRenderServiceOrigin() {
        CorsConfigurationSource source =
                new SecurityConfiguration().corsConfigurationSource("http://localhost:5500");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/csrf");
        request.addHeader("Origin", "https://attendance-monitoring-system-b72l.onrender.com");

        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertNotNull(configuration);
        assertTrue(configuration.checkOrigin(request.getHeader("Origin")) != null);
    }

    @Test
    void allowsRequestsFromDuckDnsFrontend() {
        CorsConfigurationSource source =
                new SecurityConfiguration().corsConfigurationSource("http://localhost:5500");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/csrf");
        request.addHeader("Origin", "http://ams844.duckdns.org");

        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertNotNull(configuration);
        assertTrue(configuration.checkOrigin(request.getHeader("Origin")) != null);
    }
}
