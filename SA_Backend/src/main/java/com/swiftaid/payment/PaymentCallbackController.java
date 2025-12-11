package com.swiftaid.payment;

import com.swiftaid.payment.dto.MpesaCallbackRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Separate controller for M-Pesa callback to match the URL pattern /payments/callback
 * (without /api prefix as specified in application.properties)
 */
@RestController
@RequestMapping("/payments")
@CrossOrigin(origins = "*")
public class PaymentCallbackController {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentCallbackController.class);
    private final MpesaService mpesaService;

    public PaymentCallbackController(MpesaService mpesaService) {
        this.mpesaService = mpesaService;
    }

    /**
     * Handle M-Pesa callback
     * This endpoint matches: /payments/callback (as specified in mpesa.callback-url)
     */
    @PostMapping("/callback")
    public ResponseEntity<?> handleCallback(@RequestBody MpesaCallbackRequest callbackRequest) {
        try {
            logger.info("Received M-Pesa callback");
            mpesaService.handleCallback(callbackRequest);
            
            // M-Pesa expects a specific response format
            Map<String, Object> response = new HashMap<>();
            response.put("ResultCode", 0);
            response.put("ResultDesc", "Accepted");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error handling callback: {}", e.getMessage(), e);
            
            // Still return success to M-Pesa to prevent retries
            Map<String, Object> response = new HashMap<>();
            response.put("ResultCode", 0);
            response.put("ResultDesc", "Accepted");
            
            return ResponseEntity.ok(response);
        }
    }
}

