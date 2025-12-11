package com.swiftaid.emergency;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "emergency_assignments")
public class EmergencyAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "emergency_id", nullable = false)
    private Long emergencyId;

    @Column(name = "responder_id", nullable = false)
    private Long responderId;

    @Column(name = "accepted_at", nullable = false)
    private LocalDateTime acceptedAt;

    @Column(name = "payment_amount")
    private Double paymentAmount;

    @Column(name = "payment_status", length = 20)
    private String paymentStatus; // PENDING, PAID

    @Column(name = "job_status", length = 20)
    @Enumerated(EnumType.STRING)
    private JobStatus jobStatus = JobStatus.IN_PROGRESS;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public enum JobStatus {
        IN_PROGRESS,
        COMPLETED,
        CANCELLED
    }

    @PrePersist
    protected void onCreate() {
        acceptedAt = LocalDateTime.now();
        if (paymentStatus == null) {
            paymentStatus = "PENDING";
        }
        if (jobStatus == null) {
            jobStatus = JobStatus.IN_PROGRESS;
        }
    }

    // Constructors
    public EmergencyAssignment() {
    }

    public EmergencyAssignment(Long emergencyId, Long responderId, Double paymentAmount) {
        this.emergencyId = emergencyId;
        this.responderId = responderId;
        this.paymentAmount = paymentAmount;
        this.paymentStatus = "PENDING";
    }

    // Getters
    public Long getId() {
        return id;
    }

    public Long getEmergencyId() {
        return emergencyId;
    }

    public Long getResponderId() {
        return responderId;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public Double getPaymentAmount() {
        return paymentAmount;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    // Setters
    public void setId(Long id) {
        this.id = id;
    }

    public void setEmergencyId(Long emergencyId) {
        this.emergencyId = emergencyId;
    }

    public void setResponderId(Long responderId) {
        this.responderId = responderId;
    }

    public void setAcceptedAt(LocalDateTime acceptedAt) {
        this.acceptedAt = acceptedAt;
    }

    public void setPaymentAmount(Double paymentAmount) {
        this.paymentAmount = paymentAmount;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public JobStatus getJobStatus() {
        return jobStatus;
    }

    public void setJobStatus(JobStatus jobStatus) {
        this.jobStatus = jobStatus;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}


