package com.swiftaid.review;

import com.swiftaid.emergency.EmergencyAssignment;
import com.swiftaid.emergency.EmergencyAssignmentRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "*")
public class ReviewController {
    private final ReviewRepository reviewRepository;
    private final EmergencyAssignmentRepository assignmentRepository;

    public ReviewController(ReviewRepository reviewRepository,
                           EmergencyAssignmentRepository assignmentRepository) {
        this.reviewRepository = reviewRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @GetMapping("/check/{assignmentId}")
    public ResponseEntity<?> checkReview(@PathVariable Long assignmentId, HttpServletRequest httpRequest) {
        try {
            getCurrentUserId(httpRequest); // Verify user is authenticated
            
            // Verify assignment exists
            assignmentRepository.findById(assignmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
            
            // Check if review already exists
            boolean exists = reviewRepository.findByAssignmentId(assignmentId).isPresent();
            
            return ResponseEntity.ok(Map.of("exists", exists));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to check review: " + e.getMessage()));
        }
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submitReview(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        try {
            Long userId = getCurrentUserId(httpRequest);
            
            Long assignmentId = Long.valueOf(request.get("assignmentId").toString());
            Integer rating = Integer.valueOf(request.get("rating").toString());
            String comment = request.get("comment") != null ? request.get("comment").toString() : null;
            
            if (rating < 1 || rating > 5) {
                return ResponseEntity.badRequest().body(Map.of("error", "Rating must be between 1 and 5"));
            }
            
            EmergencyAssignment assignment = assignmentRepository.findById(assignmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
            
            // Check if review already exists
            if (reviewRepository.findByAssignmentId(assignmentId).isPresent()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Review already submitted for this job"));
            }
            
            Review review = new Review();
            review.setEmergencyId(assignment.getEmergencyId());
            review.setAssignmentId(assignmentId);
            review.setUserId(userId);
            review.setResponderId(assignment.getResponderId());
            review.setRating(rating);
            review.setComment(comment);
            
            reviewRepository.save(review);
            
            return ResponseEntity.ok(Map.of("message", "Review submitted successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to submit review: " + e.getMessage()));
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
}
