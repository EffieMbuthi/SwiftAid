package com.swiftaid.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private EmailService emailService;

    private OtpService otpService;

    @BeforeEach
    void setUp() {
        otpService = new OtpService(emailService);
    }

    @Test
    void validateOtp_success() {
        // Arrange
        String email = "test@example.com";
        String generatedOtp = otpService.generateOtp(email);

        // Act
        boolean isValid = otpService.validateOtp(email, generatedOtp);

        // Assert
        assertTrue(isValid);
    }

    @Test
    void validateOtp_invalidOtp() {
        // Arrange
        String email = "test@example.com";
        otpService.generateOtp(email);

        // Act
        boolean isValid = otpService.validateOtp(email, "000000");

        // Assert
        assertFalse(isValid);
    }

    @Test
    void validateOtp_wrongEmail() {
        // Arrange
        String email1 = "test1@example.com";
        String email2 = "test2@example.com";
        String generatedOtp = otpService.generateOtp(email1);

        // Act
        boolean isValid = otpService.validateOtp(email2, generatedOtp);

        // Assert
        assertFalse(isValid);
    }

    @Test
    void validateOtp_otpRemovedAfterValidation() {
        // Arrange
        String email = "test@example.com";
        String generatedOtp = otpService.generateOtp(email);

        // Act - First validation should succeed
        boolean firstValidation = otpService.validateOtp(email, generatedOtp);
        // Second validation should fail (OTP removed)
        boolean secondValidation = otpService.validateOtp(email, generatedOtp);

        // Assert
        assertTrue(firstValidation);
        assertFalse(secondValidation);
    }

    @Test
    void generateOtp_returnsSixDigitCode() {
        // Arrange
        String email = "test@example.com";

        // Act
        String otp = otpService.generateOtp(email);

        // Assert
        assertNotNull(otp);
        assertEquals(6, otp.length());
        assertTrue(otp.matches("\\d{6}"));
    }
}

