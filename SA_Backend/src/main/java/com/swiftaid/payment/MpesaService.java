package com.swiftaid.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.swiftaid.emergency.Emergency;
import com.swiftaid.emergency.EmergencyAssignment;
import com.swiftaid.emergency.EmergencyAssignmentRepository;
import com.swiftaid.emergency.EmergencyRepository;
import com.swiftaid.model.User;
import com.swiftaid.payment.dto.*;
import com.swiftaid.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MpesaService {
    
    private static final Logger logger = LoggerFactory.getLogger(MpesaService.class);
    private final MpesaConfig mpesaConfig;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final EmergencyAssignmentRepository assignmentRepository;
    private final EmergencyRepository emergencyRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private String cachedAccessToken;
    private long tokenExpiryTime;

    public MpesaService(MpesaConfig mpesaConfig, PaymentRepository paymentRepository, UserRepository userRepository, EmergencyAssignmentRepository assignmentRepository, EmergencyRepository emergencyRepository) {
        this.mpesaConfig = mpesaConfig;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.emergencyRepository = emergencyRepository;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Get access token from M-Pesa API
     */
    public String getAccessToken() {
        // Check if token is still valid (with 5 minute buffer)
        if (cachedAccessToken != null && System.currentTimeMillis() < tokenExpiryTime - 300000) {
            logger.info("Using cached access token");
            return cachedAccessToken;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBasicAuth(mpesaConfig.getConsumerKey(), mpesaConfig.getConsumerSecret());
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<MpesaTokenResponse> response = restTemplate.exchange(
                    mpesaConfig.getTokenUrl(),
                    HttpMethod.GET,
                    entity,
                    MpesaTokenResponse.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                cachedAccessToken = response.getBody().getAccessToken();
                // Token expires in 1 hour (3600 seconds), cache for 55 minutes
                tokenExpiryTime = System.currentTimeMillis() + (55 * 60 * 1000);
                logger.info("Successfully obtained access token");
                return cachedAccessToken;
            } else {
                logger.error("Failed to get access token. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to get M-Pesa access token");
            }
        } catch (Exception e) {
            logger.error("Error getting access token: {}", e.getMessage(), e);
            throw new RuntimeException("Error getting M-Pesa access token: " + e.getMessage(), e);
        }
    }

    /**
     * Generate password for STK Push (Base64 encoded)
     * Password = Base64(Shortcode + Passkey + Timestamp)
     */
    private String generatePassword() {
        try {
            String timestamp = getTimestamp();
            String passwordString = mpesaConfig.getShortcode() + mpesaConfig.getPasskey() + timestamp;
            return Base64.getEncoder().encodeToString(passwordString.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            logger.error("Error generating password: {}", e.getMessage(), e);
            throw new RuntimeException("Error generating password", e);
        }
    }

    /**
     * Get timestamp in format yyyyMMddHHmmss
     */
    private String getTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }

    /**
     * Initiate STK Push payment
     */
    public StkPushResponse initiateStkPush(StkPushRequest request, Long userId) {
        try {
            String accessToken = getAccessToken();
            String timestamp = getTimestamp();
            String password = generatePassword();

            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("BusinessShortCode", mpesaConfig.getShortcode());
            requestBody.put("Password", password);
            requestBody.put("Timestamp", timestamp);
            requestBody.put("TransactionType", "CustomerPayBillOnline");
            requestBody.put("Amount", request.getAmount());
            requestBody.put("PartyA", request.getPhoneNumber());
            requestBody.put("PartyB", mpesaConfig.getShortcode());
            requestBody.put("PhoneNumber", request.getPhoneNumber());
            requestBody.put("CallBackURL", mpesaConfig.getCallbackUrl());
            requestBody.put("AccountReference", request.getAccountReference() != null ? 
                    request.getAccountReference() : "SwiftAid Payment");
            requestBody.put("TransactionDesc", request.getTransactionDesc() != null ? 
                    request.getTransactionDesc() : "Payment for SwiftAid service");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);
            headers.set("Origin", "*");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            logger.info("Sending STK Push request: {}", objectMapper.writeValueAsString(requestBody));

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    mpesaConfig.getStkUrl(),
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> responseBody = response.getBody();
                
                String responseCode = String.valueOf(responseBody.get("ResponseCode"));
                String responseDescription = String.valueOf(responseBody.get("ResponseDescription"));
                String customerMessage = String.valueOf(responseBody.get("CustomerMessage"));
                String merchantRequestIDResponse = String.valueOf(responseBody.get("MerchantRequestID"));
                String checkoutRequestIDResponse = String.valueOf(responseBody.get("CheckoutRequestID"));

                boolean success = "0".equals(responseCode);

                // Save payment to database
                Payment payment = new Payment();
                payment.setPhoneNumber(request.getPhoneNumber());
                payment.setAmount(request.getAmount());
                payment.setMerchantRequestID(merchantRequestIDResponse);
                payment.setCheckoutRequestID(checkoutRequestIDResponse);
                payment.setStatus(Payment.PaymentStatus.PENDING);
                payment.setAccountReference(request.getAccountReference());
                payment.setTransactionDesc(request.getTransactionDesc());
                payment.setUserId(userId);
                payment.setEmergencyId(request.getEmergencyId()); // Link to emergency if provided
                paymentRepository.save(payment);

                logger.info("STK Push initiated successfully. CheckoutRequestID: {}", checkoutRequestIDResponse);

                return new StkPushResponse(
                        merchantRequestIDResponse,
                        checkoutRequestIDResponse,
                        responseCode,
                        responseDescription,
                        customerMessage,
                        success
                );
            } else {
                logger.error("STK Push failed. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to initiate STK Push");
            }
        } catch (Exception e) {
            logger.error("Error initiating STK Push: {}", e.getMessage(), e);
            throw new RuntimeException("Error initiating STK Push: " + e.getMessage(), e);
        }
    }

    /**
     * Handle M-Pesa callback
     */
    public void handleCallback(MpesaCallbackRequest callbackRequest) {
        try {
            if (callbackRequest.getBody() == null || 
                callbackRequest.getBody().getStkCallback() == null) {
                logger.warn("Invalid callback request structure");
                return;
            }

            MpesaCallbackRequest.StkCallback stkCallback = callbackRequest.getBody().getStkCallback();
            String checkoutRequestID = stkCallback.getCheckoutRequestID();
            Integer resultCode = stkCallback.getResultCode();
            String resultDesc = stkCallback.getResultDesc();

            logger.info("Received callback for CheckoutRequestID: {}, ResultCode: {}", 
                    checkoutRequestID, resultCode);

            // Find payment by checkout request ID
            Payment payment = paymentRepository.findByCheckoutRequestID(checkoutRequestID)
                    .orElseThrow(() -> new RuntimeException("Payment not found: " + checkoutRequestID));

            // Update payment status based on result code
            if (resultCode == 0) {
                // Success - extract receipt number and transaction date
                payment.setStatus(Payment.PaymentStatus.COMPLETED);
                payment.setResultCode(String.valueOf(resultCode));
                payment.setResultDesc(resultDesc);

                if (stkCallback.getCallbackMetadata() != null && 
                    stkCallback.getCallbackMetadata().getItem() != null) {
                    for (MpesaCallbackRequest.Item item : stkCallback.getCallbackMetadata().getItem()) {
                        if ("MpesaReceiptNumber".equals(item.getName())) {
                            payment.setMpesaReceiptNumber(String.valueOf(item.getValue()));
                        } else if ("TransactionDate".equals(item.getName())) {
                            payment.setTransactionDate(String.valueOf(item.getValue()));
                        }
                    }
                }
                logger.info("Payment completed successfully. Receipt: {}", payment.getMpesaReceiptNumber());
            } else {
                // Check if user cancelled (resultCode 1032) or timeout (1037)
                // Any non-zero result code means failure/cancellation
                if (resultCode == 1032 || (resultDesc != null && resultDesc.toLowerCase().contains("cancel"))) {
                    // User cancelled
                    payment.setStatus(Payment.PaymentStatus.CANCELLED);
                } else {
                    // Other failures
                    payment.setStatus(Payment.PaymentStatus.FAILED);
                }
                payment.setResultCode(String.valueOf(resultCode));
                payment.setResultDesc(resultDesc);
                logger.warn("Payment failed/cancelled. ResultCode: {}, Description: {}", resultCode, resultDesc);
            }

            // Try to link payment to responder by phone number
            if (payment.getStatus() == Payment.PaymentStatus.COMPLETED) {
                linkPaymentToResponder(payment);
                // Auto-complete job when payment is successful
                completeJobOnPayment(payment);
            }
            
            paymentRepository.save(payment);
        } catch (Exception e) {
            logger.error("Error handling callback: {}", e.getMessage(), e);
            throw new RuntimeException("Error handling callback: " + e.getMessage(), e);
        }
    }

    /**
     * Auto-complete job when payment is successful
     */
    @Transactional
    private void completeJobOnPayment(Payment payment) {
        try {
            if (payment.getResponderId() == null || payment.getEmergencyId() == null) {
                return;
            }
            
            // Find assignment for this emergency and responder
            EmergencyAssignment assignment = assignmentRepository.findByEmergencyId(payment.getEmergencyId())
                    .filter(a -> a.getResponderId().equals(payment.getResponderId()))
                    .orElse(null);
            
            if (assignment != null && assignment.getJobStatus() == EmergencyAssignment.JobStatus.IN_PROGRESS) {
                assignment.setJobStatus(EmergencyAssignment.JobStatus.COMPLETED);
                assignment.setCompletedAt(LocalDateTime.now());
                assignment.setPaymentStatus("PAID");
                assignmentRepository.save(assignment);
                
                // Update emergency status to DONE
                Emergency emergency = emergencyRepository.findById(payment.getEmergencyId()).orElse(null);
                if (emergency != null && emergency.getStatus() != Emergency.EmergencyStatus.DONE) {
                    emergency.setStatus(Emergency.EmergencyStatus.DONE);
                    emergency.setCompletedAt(LocalDateTime.now());
                    emergencyRepository.save(emergency);
                    logger.info("Updated emergency {} status to DONE after successful payment", emergency.getId());
                }
                
                logger.info("Auto-completed job for assignment {} after successful payment", assignment.getId());
            }
        } catch (Exception e) {
            logger.warn("Could not auto-complete job on payment: {}", e.getMessage());
        }
    }

    /**
     * Link payment to responder by matching phone number
     */
    private void linkPaymentToResponder(Payment payment) {
        try {
            String paymentPhone = payment.getPhoneNumber();
            if (paymentPhone == null || paymentPhone.trim().isEmpty()) {
                return;
            }
            
            // Normalize phone number (remove spaces, ensure 254 format)
            String normalizedPhone = paymentPhone.replaceAll("\\s+", "").trim();
            if (normalizedPhone.startsWith("0")) {
                normalizedPhone = "254" + normalizedPhone.substring(1);
            } else if (!normalizedPhone.startsWith("254")) {
                normalizedPhone = "254" + normalizedPhone;
            }
            
            // Find responder with matching phone number
            List<User> allUsers = userRepository.findAll();
            for (User user : allUsers) {
                if (user.getRole() != null && "RESPONDER".equals(user.getRole().getName().name())) {
                    if (user.getPhoneNumber() != null) {
                        String userPhone = user.getPhoneNumber().replaceAll("\\s+", "").trim();
                        if (userPhone.startsWith("0")) {
                            userPhone = "254" + userPhone.substring(1);
                        } else if (!userPhone.startsWith("254")) {
                            userPhone = "254" + userPhone;
                        }
                        
                        if (normalizedPhone.equals(userPhone)) {
                            payment.setResponderId(user.getId());
                            logger.info("Linked payment {} to responder {}", payment.getId(), user.getId());
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Could not link payment to responder: {}", e.getMessage());
        }
    }

    /**
     * Get payment by checkout request ID
     */
    public java.util.Optional<Payment> getPaymentByCheckoutRequestID(String checkoutRequestID) {
        return paymentRepository.findByCheckoutRequestID(checkoutRequestID);
    }

    /**
     * Get all payments for a user
     */
    public java.util.List<Payment> getPaymentsByUserId(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}

