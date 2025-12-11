package com.swiftaid.admin;

import com.swiftaid.admin.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getDashboardStats(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            AdminStatsResponse stats = adminService.getDashboardStats();
            return ResponseEntity.ok(stats);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve stats: " + e.getMessage()));
        }
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            List<UserSummaryResponse> users = adminService.getAllUsers();
            return ResponseEntity.ok(users);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve users: " + e.getMessage()));
        }
    }

    @GetMapping("/responders")
    public ResponseEntity<?> getAllResponders(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            List<ResponderSummaryResponse> responders = adminService.getAllResponders();
            return ResponseEntity.ok(responders);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve responders: " + e.getMessage()));
        }
    }

    @GetMapping("/emergencies")
    public ResponseEntity<?> getAllEmergencies(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            List<EmergencySummaryResponse> emergencies = adminService.getAllEmergencies();
            return ResponseEntity.ok(emergencies);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve emergencies: " + e.getMessage()));
        }
    }

    @GetMapping("/payments")
    public ResponseEntity<?> getAllPayments(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            return ResponseEntity.ok(adminService.getAllPayments());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve payments: " + e.getMessage()));
        }
    }

    @GetMapping("/reviews")
    public ResponseEntity<?> getAllReviews(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            return ResponseEntity.ok(adminService.getAllReviews());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve reviews: " + e.getMessage()));
        }
    }

    @GetMapping("/job-completions")
    public ResponseEntity<?> getJobCompletions(HttpServletRequest request) {
        try {
            verifyAdminAccess(request);
            return ResponseEntity.ok(adminService.getJobCompletions());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve job completions: " + e.getMessage()));
        }
    }

    private void verifyAdminAccess(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("User not authenticated.");
        }
        
        String role = (String) request.getAttribute("userRole");
        if (role == null) {
            if (authentication.getAuthorities() != null && !authentication.getAuthorities().isEmpty()) {
                String authority = authentication.getAuthorities().iterator().next().getAuthority();
                role = authority.replace("ROLE_", "");
            }
        }
        
        if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Admin access required.");
        }
    }
}


