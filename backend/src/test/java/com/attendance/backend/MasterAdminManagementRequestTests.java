package com.attendance.backend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;

class MasterAdminManagementRequestTests {
    @Test
    void acceptsOnlyOrdinaryAdminPositions() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertTrue(validator.validate(new CreateAdminAccountRequest(
                    "teacher01",
                    "Demo Teacher",
                    "professor"
            )).isEmpty());
            assertFalse(validator.validate(new CreateAdminAccountRequest(
                    "another-master",
                    "Demo Master",
                    "master_admin"
            )).isEmpty());
        }
    }

    @Test
    void acceptsOnlySupportedAccountStatuses() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertTrue(validator.validate(new AccountStatusRequest("disabled")).isEmpty());
            assertFalse(validator.validate(new AccountStatusRequest("deleted")).isEmpty());
        }
    }

    @Test
    void rejectsNonPositiveSubjectIds() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertFalse(validator.validate(new StudentSubjectEnrollmentRequest(List.of(0))).isEmpty());
        }
    }

    @Test
    void allowsSubjectClassDetailsToBeOmitted() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertTrue(validator.validate(new CreateSubjectRequest("Biology", null, null, null)).isEmpty());
            assertTrue(validator.validate(new CreateSubjectRequest("Biology", "", "", "")).isEmpty());
            assertFalse(validator.validate(new CreateSubjectRequest(" ", null, null, null)).isEmpty());
        }
    }

    @Test
    void validatesSubjectAttendanceRequestShape() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            SaveSubjectAttendanceRequest validRequest = new SaveSubjectAttendanceRequest(
                    7,
                    LocalDate.of(2026, 11, 22),
                    List.of(new SaveSubjectAttendanceRequest.Entry("S101", "Present"))
            );
            SaveSubjectAttendanceRequest invalidRequest = new SaveSubjectAttendanceRequest(
                    0,
                    LocalDate.of(2026, 11, 22),
                    List.of(new SaveSubjectAttendanceRequest.Entry(" ", "Present"))
            );

            assertTrue(validator.validate(validRequest).isEmpty());
            assertFalse(validator.validate(invalidRequest).isEmpty());
        }
    }
}
