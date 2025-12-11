package com.swiftaid.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${swiftaid.email.enabled:false}")
    private boolean emailEnabled;

    @Autowired(required = false)
    public void setMailSender(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(String toEmail, String otp) {
        // toEmail is the email address the user entered in the form (dynamic)
        // fromEmail is the sender email configured in application.properties (static, for SMTP auth)
        
        System.out.println("Attempting to send OTP email to: " + toEmail);
        
        // Check if email is enabled and mail sender is available
        if (!emailEnabled || fromEmail == null || fromEmail.isEmpty() || mailSender == null) {
            // Fallback to console if email is not configured
            System.out.println("==========================================");
            System.out.println("OTP VERIFICATION CODE (Email not configured)");
            System.out.println("==========================================");
            System.out.println("To: " + toEmail + " (This is the email the user entered)");
            System.out.println("OTP Code: " + otp);
            System.out.println("==========================================");
            System.out.println("To enable email sending, configure SMTP settings in application.properties");
            System.out.println("Note: The 'to' email is already dynamic - it's the email the user types!");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail); // Sender email (configured in properties)
            message.setTo(toEmail); // Recipient email (from user input - DYNAMIC)
            message.setSubject("SwiftAid - OTP Verification Code");
            message.setText("Your OTP verification code is: " + otp + "\n\n" +
                    "This code will expire after verification.\n\n" +
                    "If you did not request this code, please ignore this email.");
            
            mailSender.send(message);
            System.out.println("✓ OTP email sent successfully to: " + toEmail);
        } catch (Exception e) {
            System.err.println("✗ Failed to send email to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            // Fallback to console
            System.out.println("==========================================");
            System.out.println("OTP VERIFICATION CODE (Email sending failed)");
            System.out.println("==========================================");
            System.out.println("To: " + toEmail + " (This is the email the user entered)");
            System.out.println("OTP Code: " + otp);
            System.out.println("==========================================");
        }
    }

    public void sendEmergencyAlertToContact(String toEmail, String userName, String emergencyType, 
                                            String description, Double latitude, Double longitude) {
        String locationUrl = "https://maps.google.com/?q=" + latitude + "," + longitude;
        String subject = "SwiftAid Emergency Alert";
        String body = String.format(
            "%s has triggered an emergency alert.\n\n" +
            "Type: %s\n" +
            "Description: %s\n" +
            "Location: %s\n\n" +
            "Please respond immediately if you can assist.",
            userName,
            emergencyType.toUpperCase(),
            description != null ? description : "No description provided",
            locationUrl
        );

        sendEmail(toEmail, subject, body);
    }

    public void sendEmergencyAlertToResponder(String toEmail, String emergencyType, String description,
                                              Double latitude, Double longitude, Long emergencyId) {
        String locationUrl = "https://maps.google.com/?q=" + latitude + "," + longitude;
        String subject = "SwiftAid - New " + emergencyType.toUpperCase() + " Emergency";
        String body = String.format(
            "A new %s emergency has been reported.\n\n" +
            "Type: %s\n" +
            "Description: %s\n" +
            "Location: %s\n" +
            "Emergency ID: %d\n\n" +
            "Please respond if you are available.",
            emergencyType,
            emergencyType.toUpperCase(),
            description != null ? description : "No description provided",
            locationUrl,
            emergencyId
        );

        sendEmail(toEmail, subject, body);
    }

    private void sendEmail(String toEmail, String subject, String body) {
        if (!emailEnabled || fromEmail == null || fromEmail.isEmpty() || mailSender == null) {
            System.out.println("==========================================");
            System.out.println("EMAIL NOTIFICATION (Email not configured)");
            System.out.println("==========================================");
            System.out.println("To: " + toEmail);
            System.out.println("Subject: " + subject);
            System.out.println("Body: " + body);
            System.out.println("==========================================");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            
            mailSender.send(message);
            System.out.println("✓ Emergency alert email sent successfully to: " + toEmail);
        } catch (Exception e) {
            System.err.println("✗ Failed to send emergency email to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            // Fallback to console
            System.out.println("==========================================");
            System.out.println("EMAIL NOTIFICATION (Email sending failed)");
            System.out.println("==========================================");
            System.out.println("To: " + toEmail);
            System.out.println("Subject: " + subject);
            System.out.println("Body: " + body);
            System.out.println("==========================================");
        }
    }
}
