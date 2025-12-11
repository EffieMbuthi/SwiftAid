package com.swiftaid.service;

import com.swiftaid.config.JwtUtils;
import com.swiftaid.dto.JwtResponse;
import com.swiftaid.dto.LoginRequest;
import com.swiftaid.dto.RegisterRequest;
import com.swiftaid.model.Role;
import com.swiftaid.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserService userService;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Value("${swiftaid.certificate.code}")
    private String validCertificateCode;

    public AuthService(UserService userService, OtpService otpService, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userService = userService;
        this.otpService = otpService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    public void sendEmailOtp(String email) {
        // Check if email already exists
        if (userService.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered. Please use a different email.");
        }

        // Generate and send OTP (console print)
        otpService.generateOtp(email);
    }

    public void verifyEmailOtp(String email, String otp) {
        if (!otpService.validateOtp(email, otp)) {
            throw new IllegalArgumentException("Invalid or expired OTP. Please request a new OTP.");
        }
        // Email is now verified and stored in verifiedEmails set
    }

    @Transactional
    public void register(RegisterRequest request) {
        // Validate account type
        String accountType = request.getAccountType().toUpperCase();
        
        if ("ADMIN".equals(accountType)) {
            throw new IllegalArgumentException("Admin registration is not allowed from UI");
        }

        // Check if email was verified via OTP
        if (!otpService.isEmailVerified(request.getEmail())) {
            throw new IllegalArgumentException("Email not verified. Please verify your email with OTP first.");
        }

        // Validate certificate code for responder
        if ("RESPONDER".equals(accountType)) {
            if (request.getCertificateCode() == null || request.getCertificateCode().trim().isEmpty()) {
                throw new IllegalArgumentException("Certificate code is required for responder registration");
            }
            if (!validCertificateCode.equals(request.getCertificateCode())) {
                throw new IllegalArgumentException("Invalid certificate code. Please provide the correct certificate code.");
            }
        }

        // Check if email already exists (double check)
        if (userService.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered. Please use a different email.");
        }

        // Determine role
        Role.ERole roleType;
        try {
            roleType = Role.ERole.valueOf(accountType);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid account type. Must be RESPONDER or USER");
        }

        // Create user (already verified via email OTP)
        userService.createUser(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPassword(),
                roleType
        );
        
        // Mark as verified since email was already verified
        userService.verifyUser(request.getEmail());
        
        // Remove from verified emails set
        otpService.removeVerifiedEmail(request.getEmail());
    }

    public JwtResponse login(LoginRequest request) {
        User user = userService.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        if (!user.getIsVerified()) {
            throw new IllegalArgumentException("Account not verified. Please verify your email with OTP.");
        }

        String jwt = jwtUtils.generateJwtToken(
                user.getEmail(),
                user.getId(),
                user.getRole().getName().name()
        );

        return new JwtResponse(
                jwt,
                "Bearer",
                user.getId(),
                user.getEmail(),
                user.getRole().getName().name(),
                user.getFirstName(),
                user.getLastName()
        );
    }

}

