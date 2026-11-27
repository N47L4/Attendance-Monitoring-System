package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class AdminProfilePictureServiceTests {
    private static final String USERNAME = "Master_Allan";
    private static final String ACCOUNT_COUNT_SQL = "SELECT COUNT(*) FROM `admin` WHERE username = ?";
    private static final String UPDATE_SQL = "UPDATE `admin` SET profile_picture = ? WHERE username = ?";

    @Test
    void acceptsAndStoresAValidSmallJpeg() throws IOException {
        JdbcTemplate jdbcTemplate = existingAdminJdbcTemplate();
        when(jdbcTemplate.update(eq(UPDATE_SQL), any(byte[].class), eq(USERNAME))).thenReturn(1);
        AdminProfilePictureService service = new AdminProfilePictureService(jdbcTemplate);
        String imageData = Base64.getEncoder().encodeToString(createJpeg(1, 1));

        AdminProfilePictureResponse response = service.updateProfilePicture(USERNAME, imageData);

        assertEquals(imageData, response.imageData());
    }

    @Test
    void rejectsMalformedBase64() {
        AdminProfilePictureService service =
                new AdminProfilePictureService(existingAdminJdbcTemplate());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateProfilePicture(USERNAME, "not base64")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsJpegsLargerThanTheSupportedDimensions() throws IOException {
        AdminProfilePictureService service =
                new AdminProfilePictureService(existingAdminJdbcTemplate());
        String oversizedImage = Base64.getEncoder().encodeToString(createJpeg(257, 1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateProfilePicture(USERNAME, oversizedImage)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    private JdbcTemplate existingAdminJdbcTemplate() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject(
                eq(ACCOUNT_COUNT_SQL),
                eq(Integer.class),
                eq(USERNAME)
        )).thenReturn(1);
        return jdbcTemplate;
    }

    private byte[] createJpeg(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "jpeg", output);
            return output.toByteArray();
        }
    }
}
