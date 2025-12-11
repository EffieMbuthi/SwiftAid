package com.swiftaid.service;

import com.swiftaid.config.JwtUtils;
import com.swiftaid.dto.RegisterRequest;
import com.swiftaid.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private OtpService otpService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "validCertificateCode", "12345");
    }

    @Test
    void register_success() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john.doe@example.com");
        request.setPassword("password123");
        request.setAccountType("USER");
        request.setCertificateCode(null);

        when(userService.existsByEmail(anyString())).thenReturn(false);
        doNothing().when(userService).createUser(anyString(), anyString(), anyString(), anyString(), any(Role.ERole.class));
        doNothing().when(otpService).generateOtp(anyString());

        // Act & Assert
        assertDoesNotThrow(() -> authService.register(request));
        verify(userService, times(1)).existsByEmail(request.getEmail());
        verify(userService, times(1)).createUser(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPassword(),
                Role.ERole.USER
        );
        verify(otpService, times(1)).generateOtp(request.getEmail());
    }

    @Test
    void register_invalidCertificateCode() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setEmail("jane.smith@example.com");
        request.setPassword("password123");
        request.setAccountType("RESPONDER");
        request.setCertificateCode("wrongcode");

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Invalid certificate code. Please provide the correct certificate code.", exception.getMessage());
        verify(userService, never()).createUser(anyString(), anyString(), anyString(), anyString(), any(Role.ERole.class));
    }

    @Test
    void register_adminNotAllowed() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Admin");
        request.setLastName("User");
        request.setEmail("admin@example.com");
        request.setPassword("password123");
        request.setAccountType("ADMIN");

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Admin registration is not allowed from UI", exception.getMessage());
        verify(userService, never()).createUser(anyString(), anyString(), anyString(), anyString(), any(Role.ERole.class));
    }

    @Test
    void register_duplicateEmail() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("existing@example.com");
        request.setPassword("password123");
        request.setAccountType("USER");

        when(userService.existsByEmail(anyString())).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Email already registered. Please use a different email.", exception.getMessage());
        verify(userService, never()).createUser(anyString(), anyString(), anyString(), anyString(), any(Role.ERole.class));
    }
}

