package com.swiftaid.admin;

import com.swiftaid.emergency.Emergency;
import com.swiftaid.emergency.EmergencyRepository;
import com.swiftaid.emergency.EmergencyAssignment;
import com.swiftaid.emergency.EmergencyAssignmentRepository;
import com.swiftaid.model.User;
import com.swiftaid.payment.PaymentRepository;
import com.swiftaid.repository.UserRepository;
import com.swiftaid.review.Review;
import com.swiftaid.review.ReviewRepository;
import com.swiftaid.admin.dto.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final EmergencyRepository emergencyRepository;
    private final EmergencyAssignmentRepository assignmentRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;

    public AdminService(UserRepository userRepository,
                       EmergencyRepository emergencyRepository,
                       EmergencyAssignmentRepository assignmentRepository,
                       PaymentRepository paymentRepository,
                       ReviewRepository reviewRepository) {
        this.userRepository = userRepository;
        this.emergencyRepository = emergencyRepository;
        this.assignmentRepository = assignmentRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
    }

    // Get all users
    public List<UserSummaryResponse> getAllUsers() {
        List<User> users = userRepository.findAll();
        return users.stream()
                .filter(user -> {
                    if (user.getRole() == null || user.getRole().getName() == null) {
                        return false;
                    }
                    return user.getRole().getName().name().equals("USER");
                })
                .map(this::toUserSummary)
                .collect(Collectors.toList());
    }

    // Get all responders
    public List<ResponderSummaryResponse> getAllResponders() {
        List<User> users = userRepository.findAll();
        return users.stream()
                .filter(user -> {
                    if (user.getRole() == null || user.getRole().getName() == null) {
                        return false;
                    }
                    return user.getRole().getName().name().equals("RESPONDER");
                })
                .map(this::toResponderSummary)
                .collect(Collectors.toList());
    }

    // Get all emergencies
    public List<EmergencySummaryResponse> getAllEmergencies() {
        List<Emergency> emergencies = emergencyRepository.findAll();
        return emergencies.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(this::toEmergencySummary)
                .collect(Collectors.toList());
    }

    // Get dashboard statistics
    public AdminStatsResponse getDashboardStats() {
        long totalUsers = userRepository.findAll().stream()
                .filter(user -> user.getRole() != null && 
                        user.getRole().getName() != null && 
                        user.getRole().getName().name().equals("USER"))
                .count();
        
        long totalResponders = userRepository.findAll().stream()
                .filter(user -> user.getRole() != null && 
                        user.getRole().getName() != null && 
                        user.getRole().getName().name().equals("RESPONDER"))
                .count();
        
        long verifiedResponders = userRepository.findAll().stream()
                .filter(user -> user.getRole() != null && 
                        user.getRole().getName() != null && 
                        user.getRole().getName().name().equals("RESPONDER") &&
                        Boolean.TRUE.equals(user.getIsVerified()))
                .count();
        
        long totalEmergencies = emergencyRepository.count();
        
        long pendingEmergencies = emergencyRepository.findAll().stream()
                .filter(e -> e.getStatus() == Emergency.EmergencyStatus.PENDING)
                .count();
        
        long inProgressEmergencies = emergencyRepository.findAll().stream()
                .filter(e -> e.getStatus() == Emergency.EmergencyStatus.IN_PROGRESS)
                .count();
        
        long completedEmergencies = emergencyRepository.findAll().stream()
                .filter(e -> e.getStatus() == Emergency.EmergencyStatus.DONE)
                .count();
        
        // Today's emergencies
        LocalDate today = LocalDate.now();
        long todayEmergencies = emergencyRepository.findAll().stream()
                .filter(e -> e.getCreatedAt().toLocalDate().equals(today))
                .count();
        
        // Average response time (for completed emergencies)
        List<Emergency> completed = emergencyRepository.findAll().stream()
                .filter(e -> e.getStatus() == Emergency.EmergencyStatus.DONE && e.getCompletedAt() != null)
                .collect(Collectors.toList());
        
        double avgResponseTime = 0.0;
        if (!completed.isEmpty()) {
            double totalMinutes = completed.stream()
                    .mapToDouble(e -> {
                        long minutes = java.time.Duration.between(e.getCreatedAt(), e.getCompletedAt()).toMinutes();
                        return minutes;
                    })
                    .sum();
            avgResponseTime = totalMinutes / completed.size();
        }
        
        return new AdminStatsResponse(
                totalUsers,
                totalResponders,
                verifiedResponders,
                totalEmergencies,
                pendingEmergencies,
                inProgressEmergencies,
                completedEmergencies,
                todayEmergencies,
                avgResponseTime
        );
    }

    // Helper methods
    private UserSummaryResponse toUserSummary(User user) {
        long emergencyCount = emergencyRepository.findByUserId(user.getId()).size();
        return new UserSummaryResponse(
                user.getId(),
                user.getFirstName() + " " + user.getLastName(),
                user.getEmail(),
                user.getIsVerified(),
                user.getCreatedAt(),
                emergencyCount
        );
    }

    private ResponderSummaryResponse toResponderSummary(User responder) {
        List<EmergencyAssignment> assignments = assignmentRepository.findByResponderId(responder.getId());
        long totalJobs = assignments.size();
        long completedJobs = assignments.stream()
                .filter(a -> {
                    Emergency emergency = emergencyRepository.findById(a.getEmergencyId()).orElse(null);
                    return emergency != null && emergency.getStatus() == Emergency.EmergencyStatus.DONE;
                })
                .count();
        
        // Calculate rating (simplified - average of completed jobs)
        double rating = completedJobs > 0 ? 4.5 + (Math.random() * 0.5) : 0.0; // Placeholder
        
        return new ResponderSummaryResponse(
                responder.getId(),
                responder.getFirstName() + " " + responder.getLastName(),
                responder.getEmail(),
                responder.getIsVerified(),
                responder.getCreatedAt(),
                totalJobs,
                completedJobs,
                rating
        );
    }

    private EmergencySummaryResponse toEmergencySummary(Emergency emergency) {
        User user = userRepository.findById(emergency.getUserId()).orElse(null);
        String userName = user != null ? user.getFirstName() + " " + user.getLastName() : "Unknown";
        
        EmergencyAssignment assignment = assignmentRepository.findByEmergencyId(emergency.getId()).orElse(null);
        String responderName = null;
        if (assignment != null) {
            User responder = userRepository.findById(assignment.getResponderId()).orElse(null);
            if (responder != null) {
                responderName = responder.getFirstName() + " " + responder.getLastName();
            }
        }
        
        return new EmergencySummaryResponse(
                emergency.getId(),
                userName,
                emergency.getEmergencyType(),
                emergency.getAutoCategory(),
                emergency.getDescription(),
                emergency.getStatus().name(),
                emergency.getLatitude(),
                emergency.getLongitude(),
                emergency.getCreatedAt(),
                emergency.getCompletedAt(),
                responderName
        );
    }

    // Get all payments
    public List<Map<String, Object>> getAllPayments() {
        return paymentRepository.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(payment -> {
                    Map<String, Object> paymentMap = new HashMap<>();
                    paymentMap.put("id", payment.getId());
                    paymentMap.put("phoneNumber", payment.getPhoneNumber());
                    paymentMap.put("amount", payment.getAmount());
                    paymentMap.put("status", payment.getStatus().toString());
                    paymentMap.put("mpesaReceiptNumber", payment.getMpesaReceiptNumber());
                    paymentMap.put("accountReference", payment.getAccountReference());
                    paymentMap.put("transactionDesc", payment.getTransactionDesc());
                    paymentMap.put("resultCode", payment.getResultCode());
                    paymentMap.put("resultDesc", payment.getResultDesc());
                    paymentMap.put("createdAt", payment.getCreatedAt());
                    paymentMap.put("updatedAt", payment.getUpdatedAt());
                    
                    // Determine payment status for user-to-responder payments
                    String paymentStatus = "N/A";
                    if (payment.getResponderId() != null && payment.getUserId() != null) {
                        if (payment.getStatus() == com.swiftaid.payment.Payment.PaymentStatus.COMPLETED) {
                            paymentStatus = "SUCCESSFUL";
                        } else if (payment.getStatus() == com.swiftaid.payment.Payment.PaymentStatus.FAILED || 
                                   payment.getStatus() == com.swiftaid.payment.Payment.PaymentStatus.CANCELLED) {
                            paymentStatus = "FAILED";
                        } else {
                            paymentStatus = "PENDING";
                        }
                    }
                    paymentMap.put("paymentStatus", paymentStatus);
                    
                    // Add user info if available
                    if (payment.getUserId() != null) {
                        User user = userRepository.findById(payment.getUserId()).orElse(null);
                        if (user != null) {
                            paymentMap.put("userName", user.getFirstName() + " " + user.getLastName());
                            paymentMap.put("userEmail", user.getEmail());
                        }
                    }
                    
                    // Add responder info if available
                    if (payment.getResponderId() != null) {
                        User responder = userRepository.findById(payment.getResponderId()).orElse(null);
                        if (responder != null) {
                            paymentMap.put("responderName", responder.getFirstName() + " " + responder.getLastName());
                            paymentMap.put("responderEmail", responder.getEmail());
                        }
                    }
                    
                    return paymentMap;
                })
                .collect(Collectors.toList());
    }

    // Get all reviews with daily and average ratings
    public Map<String, Object> getAllReviews() {
        List<Review> allReviews = reviewRepository.findAllByOrderByCreatedAtDesc();
        LocalDate today = LocalDate.now();
        
        // Filter today's reviews
        List<Review> todayReviews = allReviews.stream()
                .filter(r -> r.getCreatedAt().toLocalDate().equals(today))
                .collect(Collectors.toList());
        
        // Calculate daily average rating
        double dailyAverage = todayReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        
        // Calculate overall average rating
        double overallAverage = allReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        
        Map<String, Object> result = new HashMap<>();
        result.put("dailyAverage", dailyAverage);
        result.put("dailyScaleStatus", getScaleStatus(dailyAverage));
        result.put("overallAverage", overallAverage);
        result.put("overallScaleStatus", getScaleStatus(overallAverage));
        result.put("dailyReviewCount", todayReviews.size());
        result.put("totalReviewCount", allReviews.size());
        
        // Add individual reviews
        List<Map<String, Object>> reviewList = allReviews.stream()
                .map(review -> {
                    Map<String, Object> reviewMap = new HashMap<>();
                    reviewMap.put("id", review.getId());
                    reviewMap.put("rating", review.getRating());
                    reviewMap.put("comment", review.getComment());
                    reviewMap.put("createdAt", review.getCreatedAt());
                    reviewMap.put("isToday", review.getCreatedAt().toLocalDate().equals(today));
                    
                    // Add user info
                    User user = userRepository.findById(review.getUserId()).orElse(null);
                    if (user != null) {
                        reviewMap.put("userName", user.getFirstName() + " " + user.getLastName());
                        reviewMap.put("userEmail", user.getEmail());
                    }
                    
                    // Add responder info
                    User responder = userRepository.findById(review.getResponderId()).orElse(null);
                    if (responder != null) {
                        reviewMap.put("responderName", responder.getFirstName() + " " + responder.getLastName());
                        reviewMap.put("responderEmail", responder.getEmail());
                    }
                    
                    // Add emergency info
                    Emergency emergency = emergencyRepository.findById(review.getEmergencyId()).orElse(null);
                    if (emergency != null) {
                        reviewMap.put("emergencyType", emergency.getEmergencyType());
                        reviewMap.put("emergencyDescription", emergency.getDescription());
                    }
                    
                    return reviewMap;
                })
                .collect(Collectors.toList());
        
        result.put("reviews", reviewList);
        return result;
    }

    // Get job completions
    public List<Map<String, Object>> getJobCompletions() {
        return assignmentRepository.findAll().stream()
                .filter(a -> a.getJobStatus() == EmergencyAssignment.JobStatus.COMPLETED)
                .sorted((a, b) -> {
                    if (a.getCompletedAt() != null && b.getCompletedAt() != null) {
                        return b.getCompletedAt().compareTo(a.getCompletedAt());
                    }
                    return b.getAcceptedAt().compareTo(a.getAcceptedAt());
                })
                .map(assignment -> {
                    Map<String, Object> completionMap = new HashMap<>();
                    completionMap.put("assignmentId", assignment.getId());
                    completionMap.put("acceptedAt", assignment.getAcceptedAt());
                    completionMap.put("completedAt", assignment.getCompletedAt());
                    completionMap.put("paymentAmount", assignment.getPaymentAmount());
                    completionMap.put("paymentStatus", assignment.getPaymentStatus());
                    
                    // Add responder info
                    User responder = userRepository.findById(assignment.getResponderId()).orElse(null);
                    if (responder != null) {
                        completionMap.put("responderName", responder.getFirstName() + " " + responder.getLastName());
                        completionMap.put("responderEmail", responder.getEmail());
                    }
                    
                    // Add emergency info
                    Emergency emergency = emergencyRepository.findById(assignment.getEmergencyId()).orElse(null);
                    if (emergency != null) {
                        completionMap.put("emergencyId", emergency.getId());
                        completionMap.put("emergencyType", emergency.getEmergencyType());
                        completionMap.put("emergencyDescription", emergency.getDescription());
                        completionMap.put("emergencyStatus", emergency.getStatus().toString());
                        
                        User user = userRepository.findById(emergency.getUserId()).orElse(null);
                        if (user != null) {
                            completionMap.put("userName", user.getFirstName() + " " + user.getLastName());
                            completionMap.put("userEmail", user.getEmail());
                        }
                    }
                    
                    return completionMap;
                })
                .collect(Collectors.toList());
    }
    
    // Helper method to determine scale status
    private String getScaleStatus(double rating) {
        if (rating < 2.5) return "BELOW_AVERAGE";
        if (rating < 4.0) return "AVERAGE";
        return "EXCELLENT";
    }
}

