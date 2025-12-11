package com.swiftaid.emergency.dto;

import java.time.LocalDateTime;

public class EmergencyResponse {
    private Long id;
    private Long userId;
    private String emergencyType;
    private String autoCategory;
    private String description;
    private Double latitude;
    private Double longitude;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private Long assignmentId;
    private Long responderId;
    private String responderName;

    // Constructors
    public EmergencyResponse() {
    }

    public EmergencyResponse(Long id, Long userId, String emergencyType, String autoCategory,
                            String description, Double latitude, Double longitude, 
                            String status, LocalDateTime createdAt, LocalDateTime completedAt) {
        this.id = id;
        this.userId = userId;
        this.emergencyType = emergencyType;
        this.autoCategory = autoCategory;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = status;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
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

    public String getStatus() {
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

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public Long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(Long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public Long getResponderId() {
        return responderId;
    }

    public void setResponderId(Long responderId) {
        this.responderId = responderId;
    }

    public String getResponderName() {
        return responderName;
    }

    public void setResponderName(String responderName) {
        this.responderName = responderName;
    }
}

