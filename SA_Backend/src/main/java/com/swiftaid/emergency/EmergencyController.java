package com.swiftaid.emergency;

import com.swiftaid.emergency.dto.CreateEmergencyRequest;
import com.swiftaid.emergency.dto.EmergencyResponse;
import com.swiftaid.emergency.dto.EmergencyStatusResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/emergency")
@CrossOrigin(origins = "*")
public class EmergencyController {
    private final EmergencyService emergencyService;

    public EmergencyController(EmergencyService emergencyService) {
        this.emergencyService = emergencyService;
    }

    @PostMapping("/create")
    public ResponseEntity<?> createEmergency(@Valid @RequestBody CreateEmergencyRequest request,
                                            HttpServletRequest httpRequest) {
        try {
            Long userId = getCurrentUserId(httpRequest);
            String role = getCurrentUserRole(httpRequest);
            
            // Only USER and RESPONDER can create emergencies
            if ("ADMIN".equals(role)) {
                throw new AccessDeniedException("Admin users cannot create emergency alerts");
            }

            EmergencyResponse response = emergencyService.createEmergency(userId, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to create emergency: " + e.getMessage()));
        }
    }

    @GetMapping("/my-emergencies")
    public ResponseEntity<?> getMyEmergencies(HttpServletRequest httpRequest) {
        try {
            Long userId = getCurrentUserId(httpRequest);
            List<EmergencyResponse> emergencies = emergencyService.getUserEmergencies(userId);
            return ResponseEntity.ok(emergencies);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve emergencies: " + e.getMessage()));
        }
    }

    @GetMapping("/status/{id}")
    public ResponseEntity<?> getEmergencyStatus(@PathVariable Long id, HttpServletRequest httpRequest) {
        try {
            Long userId = getCurrentUserId(httpRequest);
            EmergencyStatusResponse status = emergencyService.getEmergencyStatus(id, userId);
            return ResponseEntity.ok(status);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve emergency status: " + e.getMessage()));
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return ResponseEntity.badRequest().body(errors);
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("User not authenticated.");
        }
        
        // Try to get from request attribute first (set by JwtAuthenticationFilter)
        Long userId = (Long) request.getAttribute("userId");
        if (userId != null) {
            return userId;
        }
        
        // Fallback to authentication principal
        if (authentication.getPrincipal() instanceof Long) {
            return (Long) authentication.getPrincipal();
        }
        
        throw new IllegalStateException("User ID not found in authentication");
    }

    private String getCurrentUserRole(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User not authenticated.");
        }
        
        // Try to get from request attribute first
        String role = (String) request.getAttribute("userRole");
        if (role != null) {
            return role;
        }
        
        // Fallback to authorities
        if (authentication.getAuthorities() != null && !authentication.getAuthorities().isEmpty()) {
            String authority = authentication.getAuthorities().iterator().next().getAuthority();
            return authority.replace("ROLE_", "");
        }
        
        throw new IllegalStateException("User role not found");
    }
}

