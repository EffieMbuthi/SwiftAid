package com.swiftaid.admin.dto;

import java.time.LocalDateTime;

public class EmergencySummaryResponse {
    private Long id;
    private String userName;
    private String emergencyType;
    private String autoCategory;
    private String description;
    private String status;
    private Double latitude;
    private Double longitude;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String responderName;

    public EmergencySummaryResponse() {
    }

    public EmergencySummaryResponse(Long id, String userName, String emergencyType, String autoCategory, String description, String status, Double latitude, Double longitude, LocalDateTime createdAt, LocalDateTime completedAt, String responderName) {
        this.id = id;
        this.userName = userName;
        this.emergencyType = emergencyType;
        this.autoCategory = autoCategory;
        this.description = description;
        this.status = status;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.responderName = responderName;
    }

    // Getters
    public Long getId() { return id; }
    public String getUserName() { return userName; }
    public String getEmergencyType() { return emergencyType; }
    public String getAutoCategory() { return autoCategory; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getResponderName() { return responderName; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setUserName(String userName) { this.userName = userName; }
    public void setEmergencyType(String emergencyType) { this.emergencyType = emergencyType; }
    public void setAutoCategory(String autoCategory) { this.autoCategory = autoCategory; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(String status) { this.status = status; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public void setResponderName(String responderName) { this.responderName = responderName; }
}


