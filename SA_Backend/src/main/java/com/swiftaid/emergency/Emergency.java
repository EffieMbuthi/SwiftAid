package com.swiftaid.emergency;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "emergencies")
public class Emergency {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "emergency_type", nullable = false, length = 50)
    private String emergencyType; // fire, police, medical, other

    @Column(name = "auto_category", length = 50)
    private String autoCategory; // Auto-categorized: fire, police, medical

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private EmergencyStatus status = EmergencyStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = EmergencyStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        if (status == EmergencyStatus.DONE && completedAt == null) {
            completedAt = LocalDateTime.now();
        }
    }

    public enum EmergencyStatus {
        PENDING,
        IN_PROGRESS,
        DONE
    }

    // Constructors
    public Emergency() {
    }

    public Emergency(Long userId, String emergencyType, String autoCategory, String description, 
                     Double latitude, Double longitude) {
        this.userId = userId;
        this.emergencyType = emergencyType;
        this.autoCategory = autoCategory;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = EmergencyStatus.PENDING;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmergencyType() {
        return emergencyType;
    }

    public String getAutoCategory() {
        return autoCategory;
    }

    public String getDescription() {
        return description;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public EmergencyStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    // Setters
    public void setId(Long id) {
        this.id = id;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setEmergencyType(String emergencyType) {
        this.emergencyType = emergencyType;
    }

    public void setAutoCategory(String autoCategory) {
        this.autoCategory = autoCategory;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public void setStatus(EmergencyStatus status) {
        this.status = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}

