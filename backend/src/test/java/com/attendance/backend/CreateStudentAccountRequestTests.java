package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;

class CreateStudentAccountRequestTests {
    @Test
    void acceptsEightCharacterAndLongerPasswords() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertTrue(validator.validate(requestWithPassword("12345678")).isEmpty());
            assertTrue(validator.validate(requestWithPassword("a-longer-demo-password")).isEmpty());
        }
    }

    @Test
    void rejectsPasswordsShorterThanEightCharacters() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertFalse(validator.validate(requestWithPassword("1234567")).isEmpty());
        }
    }

    @Test
    void requiresClassPlacement() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            CreateStudentAccountRequest request = new CreateStudentAccountRequest(
                    "STUDENT01",
                    "student01",
                    "12345678",
                    "Demo Student",
                    "11",
                    " ",
                    "A"
            );
            assertFalse(validator.validate(request).isEmpty());
        }
    }

    private CreateStudentAccountRequest requestWithPassword(String password) {
        return new CreateStudentAccountRequest(
                "STUDENT01",
                "student01",
                password,
                "Demo Student",
                "11",
                "STEM",
                "A"
        );
    }
}
