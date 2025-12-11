package com.swiftaid.responder;

import com.swiftaid.emergency.EmergencyAssignment;
import com.swiftaid.responder.dto.*;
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
@RequestMapping("/api/responder")
@CrossOrigin(origins = "*")
public class ResponderController {
    private final ResponderService responderService;

    public ResponderController(ResponderService responderService) {
        this.responderService = responderService;
    }

    @GetMapping("/active-emergencies")
    public ResponseEntity<?> getActiveEmergencies(HttpServletRequest request) {
        try {
            String role = getCurrentUserRole(request);
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can access this endpoint");
            }

            List<ActiveEmergencyResponse> emergencies = responderService.getActiveEmergencies();
            return ResponseEntity.ok(emergencies);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve active emergencies: " + e.getMessage()));
        }
    }

    @PostMapping("/accept-emergency/{emergencyId}")
    public ResponseEntity<?> acceptEmergency(@PathVariable Long emergencyId, HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can accept emergencies");
            }

            EmergencyAssignment assignment = responderService.acceptEmergency(responderId, emergencyId);
            
            // Return assignment details
            return ResponseEntity.ok(Map.of(
                "message", "Emergency accepted successfully",
                "assignmentId", assignment.getId()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to accept emergency: " + e.getMessage()));
        }
    }

    @PostMapping("/complete-job/{assignmentId}")
    public ResponseEntity<?> completeJob(@PathVariable Long assignmentId, HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can complete jobs");
            }

            responderService.completeJob(responderId, assignmentId);
            
            return ResponseEntity.ok(Map.of("message", "Job completed successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to complete job: " + e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats(HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can access stats");
            }

            ResponderStatsResponse stats = responderService.getResponderStats(responderId);
            return ResponseEntity.ok(stats);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve stats: " + e.getMessage()));
        }
    }

    @GetMapping("/today-performance")
    public ResponseEntity<?> getTodayPerformance(HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can access performance data");
            }

            TodayPerformanceResponse performance = responderService.getTodayPerformance(responderId);
            return ResponseEntity.ok(performance);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve performance: " + e.getMessage()));
        }
    }

    @GetMapping("/earnings")
    public ResponseEntity<?> getEarnings(HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can access earnings");
            }

            EarningsResponse earnings = responderService.getEarnings(responderId);
            return ResponseEntity.ok(earnings);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve earnings: " + e.getMessage()));
        }
    }

    @GetMapping("/recent-jobs")
    public ResponseEntity<?> getRecentJobs(HttpServletRequest request) {
        try {
            Long responderId = getCurrentUserId(request);
            String role = getCurrentUserRole(request);
            
            if (!"RESPONDER".equals(role)) {
                throw new AccessDeniedException("Only responders can access recent jobs");
            }

            List<RecentJobResponse> jobs = responderService.getRecentJobs(responderId);
            return ResponseEntity.ok(jobs);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve recent jobs: " + e.getMessage()));
        }
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("User not authenticated.");
        }
        
        Long userId = (Long) request.getAttribute("userId");
        if (userId != null) {
            return userId;
        }
        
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
        
        String role = (String) request.getAttribute("userRole");
        if (role != null) {
            return role;
        }
        
        if (authentication.getAuthorities() != null && !authentication.getAuthorities().isEmpty()) {
            String authority = authentication.getAuthorities().iterator().next().getAuthority();
            return authority.replace("ROLE_", "");
        }
        
        throw new IllegalStateException("User role not found");
    }
}
