package com.attendance.backend;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminProfilePictureService {
    private static final int MAX_IMAGE_BYTES = 256 * 1024;
    private static final int MAX_IMAGE_DIMENSION = 256;
    private final JdbcTemplate jdbcTemplate;

    public AdminProfilePictureService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminProfilePictureResponse getProfilePicture(String username) {
        List<byte[]> images = jdbcTemplate.query(
                "SELECT profile_picture FROM `admin` WHERE username = ?",
                (resultSet, rowNumber) -> resultSet.getBytes("profile_picture"),
                username
        );
        if (images.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Admin account was not found.");
        }
        byte[] image = images.get(0);
        return new AdminProfilePictureResponse(
                image == null ? null : Base64.getEncoder().encodeToString(image)
        );
    }

    @Transactional
    public AdminProfilePictureResponse updateProfilePicture(String username, String imageData) {
        Integer accountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `admin` WHERE username = ?",
                Integer.class,
                username
        );
        if (accountCount == null || accountCount != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Admin account was not found.");
        }

        byte[] image = imageData == null ? null : decodeAndValidateJpeg(imageData);
        jdbcTemplate.update(
                "UPDATE `admin` SET profile_picture = ? WHERE username = ?",
                image,
                username
        );
        return new AdminProfilePictureResponse(
                image == null ? null : Base64.getEncoder().encodeToString(image)
        );
    }

    private byte[] decodeAndValidateJpeg(String imageData) {
        if (imageData.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Profile picture data must be a JPEG image or null to remove it."
            );
        }

        byte[] image;
        try {
            image = Base64.getDecoder().decode(imageData);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture data is not valid Base64.");
        }
        if (image.length == 0 || image.length > MAX_IMAGE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture must be 256 KB or smaller.");
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(image))) {
            if (input == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture is not a valid JPEG image.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture is not a valid JPEG image.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName())
                        || reader.getWidth(0) > MAX_IMAGE_DIMENSION
                        || reader.getHeight(0) > MAX_IMAGE_DIMENSION
                        || reader.read(0) == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Profile picture must be a valid JPEG image no larger than 256 by 256 pixels."
                    );
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile picture could not be decoded.");
        }
        return image;
    }
}
