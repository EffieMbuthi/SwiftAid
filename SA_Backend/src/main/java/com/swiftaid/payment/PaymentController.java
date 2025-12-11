package com.swiftaid.payment;

import com.swiftaid.config.JwtUtils;
import com.swiftaid.payment.dto.StkPushRequest;
import com.swiftaid.payment.dto.StkPushResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);
    private final MpesaService mpesaService;
    private final JwtUtils jwtUtils;

    public PaymentController(MpesaService mpesaService, JwtUtils jwtUtils) {
        this.mpesaService = mpesaService;
        this.jwtUtils = jwtUtils;
    }

    /**
     * Initiate STK Push payment
     */
    @PostMapping("/stk-push")
    public ResponseEntity<?> initiatePayment(
            @Valid @RequestBody StkPushRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        try {
            Long userId = null;
            
            // Extract user ID from JWT if provided
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                if (jwtUtils.validateJwtToken(token)) {
                    userId = jwtUtils.getUserIdFromJwtToken(token);
                }
            }

            StkPushResponse response = mpesaService.initiateStkPush(request, userId);
            
            if (response.isSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of(
                                "success", false,
                                "message", response.getCustomerMessage(),
                                "error", response.getResponseDescription()
                        ));
            }
        } catch (Exception e) {
            logger.error("Error initiating payment: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to initiate payment",
                            "error", e.getMessage()
                    ));
        }
    }


    /**
     * Get payment status by checkout request ID
     */
    @GetMapping("/status/{checkoutRequestID}")
    public ResponseEntity<?> getPaymentStatus(@PathVariable String checkoutRequestID) {
        try {
            Payment payment = mpesaService.getPaymentByCheckoutRequestID(checkoutRequestID)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));

            Map<String, Object> response = new HashMap<>();
            response.put("checkoutRequestID", payment.getCheckoutRequestID());
            response.put("status", payment.getStatus().toString());
            response.put("amount", payment.getAmount());
            response.put("phoneNumber", payment.getPhoneNumber());
            response.put("mpesaReceiptNumber", payment.getMpesaReceiptNumber());
            response.put("transactionDate", payment.getTransactionDate());
            response.put("resultDesc", payment.getResultDesc());
            response.put("createdAt", payment.getCreatedAt());
            response.put("accountReference", payment.getAccountReference());
            response.put("transactionDesc", payment.getTransactionDesc());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error getting payment status: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all payments for the current user
     */
    @GetMapping("/my-payments")
    public ResponseEntity<?> getMyPayments(
            @RequestHeader("Authorization") String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Unauthorized"));
            }

            String token = authHeader.substring(7);
            if (!jwtUtils.validateJwtToken(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Invalid token"));
            }

            Long userId = jwtUtils.getUserIdFromJwtToken(token);
            java.util.List<Payment> payments = mpesaService.getPaymentsByUserId(userId);

            return ResponseEntity.ok(payments);
        } catch (Exception e) {
            logger.error("Error getting user payments: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}

