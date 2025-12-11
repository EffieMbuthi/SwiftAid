package com.swiftaid.admin.dto;

import java.time.LocalDateTime;

public class ResponderSummaryResponse {
    private Long id;
    private String fullName;
    private String email;
    private Boolean isVerified;
    private LocalDateTime createdAt;
    private Long totalJobs;
    private Long completedJobs;
    private Double rating;

    public ResponderSummaryResponse() {
    }

    public ResponderSummaryResponse(Long id, String fullName, String email, Boolean isVerified, LocalDateTime createdAt, Long totalJobs, Long completedJobs, Double rating) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.isVerified = isVerified;
        this.createdAt = createdAt;
        this.totalJobs = totalJobs;
        this.completedJobs = completedJobs;
        this.rating = rating;
    }

    // Getters
    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Boolean getIsVerified() { return isVerified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getTotalJobs() { return totalJobs; }
    public Long getCompletedJobs() { return completedJobs; }
    public Double getRating() { return rating; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setEmail(String email) { this.email = email; }
    public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setTotalJobs(Long totalJobs) { this.totalJobs = totalJobs; }
    public void setCompletedJobs(Long completedJobs) { this.completedJobs = completedJobs; }
    public void setRating(Double rating) { this.rating = rating; }
}


