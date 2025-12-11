package com.swiftaid.service;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class SendGridEmailService {
    
    @Value("${sendgrid.api.key:}")
    private String sendGridApiKey;
    
    @Value("${sendgrid.from.email:noreply@swiftaid.com}")
    private String fromEmail;
    
    @Value("${sendgrid.enabled:false}")
    private boolean sendGridEnabled;

    public void sendOtpEmail(String toEmail, String otp) {
        System.out.println("Attempting to send OTP email to: " + toEmail);
        
        // Check if SendGrid is enabled and configured
        if (!sendGridEnabled || sendGridApiKey == null || sendGridApiKey.isEmpty()) {
            // Fallback to console
            System.out.println("==========================================");
            System.out.println("OTP VERIFICATION CODE (SendGrid not configured)");
            System.out.println("==========================================");
            System.out.println("To: " + toEmail);
            System.out.println("OTP Code: " + otp);
            System.out.println("==========================================");
            System.out.println("To enable SendGrid email sending:");
            System.out.println("1. Sign up at https://sendgrid.com (free tier available)");
            System.out.println("2. Get your API key from SendGrid dashboard");
            System.out.println("3. Add to application.properties: sendgrid.api.key=YOUR_API_KEY");
            return;
        }

        try {
            Email from = new Email(fromEmail);
            Email to = new Email(toEmail);
            String subject = "SwiftAid - OTP Verification Code";
            Content content = new Content("text/plain", 
                "Your OTP verification code is: " + otp + "\n\n" +
                "This code will expire after verification.\n\n" +
                "If you did not request this code, please ignore this email.");
            
            Mail mail = new Mail(from, subject, to, content);
            
            SendGrid sg = new SendGrid(sendGridApiKey);
            Request request = new Request();
            
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            
            Response response = sg.api(request);
            
            if (response.getStatusCode() >= 200 && response.getStatusCode() < 300) {
                System.out.println("✓ OTP email sent successfully to: " + toEmail);
            } else {
                System.err.println("✗ Failed to send email. Status: " + response.getStatusCode());
                System.err.println("Response body: " + response.getBody());
                // Fallback to console
                printOtpToConsole(toEmail, otp);
            }
        } catch (IOException e) {
            System.err.println("✗ Failed to send email to " + toEmail + ": " + e.getMessage());
            e.printStackTrace();
            // Fallback to console
            printOtpToConsole(toEmail, otp);
        }
    }
    
    private void printOtpToConsole(String toEmail, String otp) {
        System.out.println("==========================================");
        System.out.println("OTP VERIFICATION CODE (Email sending failed)");
        System.out.println("==========================================");
        System.out.println("To: " + toEmail);
        System.out.println("OTP Code: " + otp);
        System.out.println("==========================================");
    }
}

