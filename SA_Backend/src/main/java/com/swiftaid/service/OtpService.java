package com.swiftaid.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {
    private final Map<String, String> otpStore = new ConcurrentHashMap<>();
    private final Set<String> verifiedEmails = ConcurrentHashMap.newKeySet();
    private final Random random = new Random();
    private EmailService emailService;
    private SendGridEmailService sendGridEmailService;

    public OtpService(EmailService emailService) {
        this.emailService = emailService;
    }

    @Autowired(required = false)
    public void setSendGridEmailService(SendGridEmailService sendGridEmailService) {
        this.sendGridEmailService = sendGridEmailService;
    }

    public String generateOtp(String email) {
        // Generate 6-digit OTP
        String otp = String.format("%06d", random.nextInt(1000000));
        otpStore.put(email, otp);
        
        // Try SendGrid first, fallback to regular email service
        if (sendGridEmailService != null) {
            sendGridEmailService.sendOtpEmail(email, otp);
        } else if (emailService != null) {
            emailService.sendOtpEmail(email, otp);
        } else {
            // Final fallback to console
            System.out.println("==========================================");
            System.out.println("OTP VERIFICATION CODE");
            System.out.println("==========================================");
            System.out.println("To: " + email);
            System.out.println("OTP Code: " + otp);
            System.out.println("==========================================");
        }
        
        return otp;
    }

    public boolean validateOtp(String email, String otp) {
        String storedOtp = otpStore.get(email);
        if (storedOtp != null && storedOtp.equals(otp)) {
            otpStore.remove(email); // Remove OTP after successful validation
            verifiedEmails.add(email); // Mark email as verified
            return true;
        }
        return false;
    }

    public boolean isEmailVerified(String email) {
        return verifiedEmails.contains(email);
    }

    public void removeOtp(String email) {
        otpStore.remove(email);
    }

    public void removeVerifiedEmail(String email) {
        verifiedEmails.remove(email);
    }
}

