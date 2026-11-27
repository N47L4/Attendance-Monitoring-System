package com.attendance.backend;

import java.security.SecureRandom;
import java.util.Base64;

public final class TemporaryPasswordGenerator {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private TemporaryPasswordGenerator() {
    }

    public static String generate() {
        byte[] randomBytes = new byte[12];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}
