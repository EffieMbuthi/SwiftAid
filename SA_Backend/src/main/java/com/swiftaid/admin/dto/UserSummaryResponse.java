package com.swiftaid.admin.dto;

import java.time.LocalDateTime;

public class UserSummaryResponse {
    private Long id;
    private String fullName;
    private String email;
    private Boolean isVerified;
    private LocalDateTime createdAt;
    private Long emergencyCount;

    public UserSummaryResponse() {
    }

    public UserSummaryResponse(Long id, String fullName, String email, Boolean isVerified, LocalDateTime createdAt, Long emergencyCount) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.isVerified = isVerified;
        this.createdAt = createdAt;
        this.emergencyCount = emergencyCount;
    }

    // Getters
    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Boolean getIsVerified() { return isVerified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getEmergencyCount() { return emergencyCount; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setEmail(String email) { this.email = email; }
    public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setEmergencyCount(Long emergencyCount) { this.emergencyCount = emergencyCount; }
}


