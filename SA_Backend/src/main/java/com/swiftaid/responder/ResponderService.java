package com.swiftaid.responder;

import com.swiftaid.emergency.Emergency;
import com.swiftaid.emergency.EmergencyAssignment;
import com.swiftaid.emergency.EmergencyAssignmentRepository;
import com.swiftaid.emergency.EmergencyRepository;
import com.swiftaid.model.User;
import com.swiftaid.payment.Payment;
import com.swiftaid.payment.PaymentRepository;
import com.swiftaid.repository.UserRepository;
import com.swiftaid.review.Review;
import com.swiftaid.review.ReviewRepository;
import com.swiftaid.responder.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ResponderService {
    private final EmergencyRepository emergencyRepository;
    private final EmergencyAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;

    public ResponderService(EmergencyRepository emergencyRepository,
                           EmergencyAssignmentRepository assignmentRepository,
                           UserRepository userRepository,
                           PaymentRepository paymentRepository,
                           ReviewRepository reviewRepository) {
        this.emergencyRepository = emergencyRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
    }

    // Get active emergencies available for responders
    public List<ActiveEmergencyResponse> getActiveEmergencies() {
        // Get all PENDING emergencies (all types: medical, fire, police, accident, personal safety)
        List<Emergency> allEmergencies = emergencyRepository.findAll();
        List<Emergency> pendingEmergencies = allEmergencies.stream()
            .filter(e -> e.getStatus() == Emergency.EmergencyStatus.PENDING)
            .collect(Collectors.toList());
        
        // Filter out already assigned emergencies
        return pendingEmergencies.stream()
            .filter(e -> !assignmentRepository.findByEmergencyId(e.getId()).isPresent())
            .map(this::toActiveEmergencyResponse)
            .collect(Collectors.toList());
    }

    // Accept an emergency
    @Transactional
    public EmergencyAssignment acceptEmergency(Long responderId, Long emergencyId) {
        // Check if responder has an active job
        List<EmergencyAssignment> activeAssignments = assignmentRepository
            .findByResponderIdAndJobStatus(responderId, EmergencyAssignment.JobStatus.IN_PROGRESS);
        
        if (!activeAssignments.isEmpty()) {
            throw new IllegalArgumentException("You already have an active job. Please complete it before accepting a new one.");
        }
        
        Emergency emergency = emergencyRepository.findById(emergencyId)
            .orElseThrow(() -> new IllegalArgumentException("Emergency not found"));
        
        if (emergency.getStatus() != Emergency.EmergencyStatus.PENDING) {
            throw new IllegalArgumentException("Emergency is no longer available");
        }
        
        if (assignmentRepository.findByEmergencyId(emergencyId).isPresent()) {
            throw new IllegalArgumentException("Emergency has already been accepted");
        }
        
        // Calculate payment amount based on priority (simplified)
        Double paymentAmount = calculatePayment(emergency);
        
        EmergencyAssignment assignment = new EmergencyAssignment(emergencyId, responderId, paymentAmount);
        assignment.setJobStatus(EmergencyAssignment.JobStatus.IN_PROGRESS);
        assignment = assignmentRepository.save(assignment);
        
        // Update emergency status
        emergency.setStatus(Emergency.EmergencyStatus.IN_PROGRESS);
        emergencyRepository.save(emergency);
        
        return assignment;
    }

    // Get responder stats
    public ResponderStatsResponse getResponderStats(Long responderId) {
        List<EmergencyAssignment> allAssignments = assignmentRepository.findByResponderId(responderId);
        
        long totalJobs = allAssignments.size();
        long completedJobs = allAssignments.stream()
            .filter(a -> {
                Emergency e = emergencyRepository.findById(a.getEmergencyId()).orElse(null);
                return e != null && e.getStatus() == Emergency.EmergencyStatus.DONE;
            })
            .count();
        
        double totalEarnings = allAssignments.stream()
            .filter(a -> "PAID".equals(a.getPaymentStatus()))
            .mapToDouble(a -> a.getPaymentAmount() != null ? a.getPaymentAmount() : 0.0)
            .sum();
        
        // Calculate average rating from actual reviews
        List<Review> reviews = reviewRepository.findByResponderIdOrderByCreatedAtDesc(responderId);
        double avgRating = 0.0;
        if (!reviews.isEmpty()) {
            avgRating = reviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        }
        
        // Calculate average response time
        double avgResponseTime = calculateAverageResponseTime(responderId);
        
        return new ResponderStatsResponse(
            responderId,
            totalJobs,
            completedJobs,
            totalEarnings,
            avgRating,
            avgResponseTime
        );
    }

    // Get today's performance
    public TodayPerformanceResponse getTodayPerformance(Long responderId) {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);
        
        List<EmergencyAssignment> todayAssignments = assignmentRepository
            .findByResponderIdAndAcceptedAtBetween(responderId, startOfDay, endOfDay);
        
        long jobsDone = todayAssignments.stream()
            .filter(a -> {
                Emergency e = emergencyRepository.findById(a.getEmergencyId()).orElse(null);
                return e != null && e.getStatus() == Emergency.EmergencyStatus.DONE;
            })
            .count();
        
        double earned = todayAssignments.stream()
            .filter(a -> "PAID".equals(a.getPaymentStatus()))
            .mapToDouble(a -> a.getPaymentAmount() != null ? a.getPaymentAmount() : 0.0)
            .sum();
        
        double avgTime = calculateTodayAverageTime(responderId, todayAssignments);
        
        // Calculate today's rating from reviews
        double rating = 0.0;
        List<Review> todayReviews = reviewRepository.findAllByOrderByCreatedAtDesc().stream()
            .filter(r -> r.getResponderId().equals(responderId))
            .filter(r -> r.getCreatedAt().toLocalDate().equals(today))
            .collect(Collectors.toList());
        if (!todayReviews.isEmpty()) {
            rating = todayReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        }
        
        return new TodayPerformanceResponse(jobsDone, earned, avgTime, rating);
    }

    // Get earnings data - uses actual payments
    public EarningsResponse getEarnings(Long responderId) {
        // Get actual payments for this responder
        List<Payment> payments = paymentRepository.findByResponderIdOrderByCreatedAtDesc(responderId);
        
        // Calculate total earnings from completed payments this month
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        LocalDateTime startOfMonth = firstDayOfMonth.atStartOfDay();
        
        double totalEarnings = payments.stream()
            .filter(p -> p.getStatus() == Payment.PaymentStatus.COMPLETED)
            .filter(p -> p.getCreatedAt().isAfter(startOfMonth))
            .mapToDouble(p -> p.getAmount() != null ? p.getAmount() : 0.0)
            .sum();
        
        // Get recent jobs (last 10)
        List<RecentJobResponse> recentJobs = assignmentRepository.findByResponderId(responderId)
            .stream()
            .sorted((a, b) -> b.getAcceptedAt().compareTo(a.getAcceptedAt()))
            .limit(10)
            .map(this::toRecentJobResponse)
            .filter(job -> job != null)
            .collect(Collectors.toList());
        
        return new EarningsResponse(totalEarnings, recentJobs);
    }

    // Get recent jobs
    public List<RecentJobResponse> getRecentJobs(Long responderId) {
        return assignmentRepository.findByResponderId(responderId)
            .stream()
            .sorted((a, b) -> b.getAcceptedAt().compareTo(a.getAcceptedAt()))
            .map(this::toRecentJobResponse)
            .filter(job -> job != null)
            .collect(Collectors.toList());
    }

    // Complete a job
    @Transactional
    public void completeJob(Long responderId, Long assignmentId) {
        EmergencyAssignment assignment = assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
        
        if (!assignment.getResponderId().equals(responderId)) {
            throw new IllegalArgumentException("You can only complete your own jobs");
        }
        
        if (assignment.getJobStatus() == EmergencyAssignment.JobStatus.COMPLETED) {
            throw new IllegalArgumentException("Job is already completed");
        }
        
        assignment.setJobStatus(EmergencyAssignment.JobStatus.COMPLETED);
        assignment.setCompletedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);
        
        // Update emergency status
        Emergency emergency = emergencyRepository.findById(assignment.getEmergencyId())
            .orElse(null);
        if (emergency != null) {
            emergency.setStatus(Emergency.EmergencyStatus.DONE);
            emergency.setCompletedAt(LocalDateTime.now());
            emergencyRepository.save(emergency);
        }
    }

    // Helper methods
    private ActiveEmergencyResponse toActiveEmergencyResponse(Emergency emergency) {
        User user = userRepository.findById(emergency.getUserId()).orElse(null);
        String patientName = user != null ? user.getFirstName() + " " + user.getLastName() : "Unknown";
        
        // Calculate time ago
        long minutesAgo = java.time.Duration.between(emergency.getCreatedAt(), LocalDateTime.now()).toMinutes();
        
        // Determine priority based on time and type
        String priority = determinePriority(emergency, minutesAgo);
        
        // Calculate payment (simplified)
        Double payment = calculatePayment(emergency);
        
        return new ActiveEmergencyResponse(
            emergency.getId(),
            patientName,
            emergency.getDescription() != null ? emergency.getDescription() : "Emergency alert",
            emergency.getLatitude(),
            emergency.getLongitude(),
            minutesAgo,
            priority,
            payment
        );
    }

    private RecentJobResponse toRecentJobResponse(EmergencyAssignment assignment) {
        Emergency emergency = emergencyRepository.findById(assignment.getEmergencyId()).orElse(null);
        if (emergency == null) {
            return null;
        }
        
        User user = userRepository.findById(emergency.getUserId()).orElse(null);
        String patientName = user != null ? user.getFirstName() + " " + user.getLastName() : "Unknown";
        
        long hoursAgo = java.time.Duration.between(assignment.getAcceptedAt(), LocalDateTime.now()).toHours();
        String jobId = "J" + assignment.getId();
        
        return new RecentJobResponse(
            jobId,
            patientName,
            hoursAgo,
            assignment.getPaymentAmount() != null ? assignment.getPaymentAmount() : 0.0,
            assignment.getPaymentStatus(),
            emergency.getStatus().name()
        );
    }

    private Double calculatePayment(Emergency emergency) {
        // Simple payment calculation based on emergency type
        switch (emergency.getAutoCategory()) {
            case "medical":
                return 1800.0 + (Math.random() * 700); // 1800-2500
            case "fire":
                return 2200.0 + (Math.random() * 800); // 2200-3000
            case "police":
                return 2000.0 + (Math.random() * 1000); // 2000-3000
            default:
                return 1500.0 + (Math.random() * 500); // 1500-2000
        }
    }

    private String determinePriority(Emergency emergency, long minutesAgo) {
        if (minutesAgo <= 2) {
            return "HIGH";
        } else if (minutesAgo <= 5) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }

    private double calculateAverageResponseTime(Long responderId) {
        List<EmergencyAssignment> assignments = assignmentRepository.findByResponderId(responderId);
        List<Double> responseTimes = assignments.stream()
            .map(a -> {
                Emergency e = emergencyRepository.findById(a.getEmergencyId()).orElse(null);
                if (e != null && e.getStatus() == Emergency.EmergencyStatus.DONE && e.getCompletedAt() != null) {
                    long minutes = java.time.Duration.between(e.getCreatedAt(), e.getCompletedAt()).toMinutes();
                    return (double) minutes;
                }
                return null;
            })
            .filter(rt -> rt != null)
            .collect(Collectors.toList());
        
        if (responseTimes.isEmpty()) {
            return 0.0;
        }
        
        return responseTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private double calculateTodayAverageTime(Long responderId, List<EmergencyAssignment> todayAssignments) {
        List<Double> responseTimes = todayAssignments.stream()
            .map(a -> {
                Emergency e = emergencyRepository.findById(a.getEmergencyId()).orElse(null);
                if (e != null && e.getStatus() == Emergency.EmergencyStatus.DONE && e.getCompletedAt() != null) {
                    long minutes = java.time.Duration.between(e.getCreatedAt(), e.getCompletedAt()).toMinutes();
                    return (double) minutes;
                }
                return null;
            })
            .filter(rt -> rt != null)
            .collect(Collectors.toList());
        
        if (responseTimes.isEmpty()) {
            return 0.0;
        }
        
        return responseTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }
}

