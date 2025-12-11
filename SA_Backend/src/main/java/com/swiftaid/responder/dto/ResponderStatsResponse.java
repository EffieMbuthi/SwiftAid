package com.swiftaid.responder.dto;

public class ResponderStatsResponse {
    private Long responderId;
    private Long totalJobs;
    private Long completedJobs;
    private Double totalEarnings;
    private Double averageRating;
    private Double averageResponseTime;

    public ResponderStatsResponse() {
    }

    public ResponderStatsResponse(Long responderId, Long totalJobs, Long completedJobs,
                                  Double totalEarnings, Double averageRating, Double averageResponseTime) {
        this.responderId = responderId;
        this.totalJobs = totalJobs;
        this.completedJobs = completedJobs;
        this.totalEarnings = totalEarnings;
        this.averageRating = averageRating;
        this.averageResponseTime = averageResponseTime;
    }

    // Getters
    public Long getResponderId() { return responderId; }
    public Long getTotalJobs() { return totalJobs; }
    public Long getCompletedJobs() { return completedJobs; }
    public Double getTotalEarnings() { return totalEarnings; }
    public Double getAverageRating() { return averageRating; }
    public Double getAverageResponseTime() { return averageResponseTime; }

    // Setters
    public void setResponderId(Long responderId) { this.responderId = responderId; }
    public void setTotalJobs(Long totalJobs) { this.totalJobs = totalJobs; }
    public void setCompletedJobs(Long completedJobs) { this.completedJobs = completedJobs; }
    public void setTotalEarnings(Double totalEarnings) { this.totalEarnings = totalEarnings; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
    public void setAverageResponseTime(Double averageResponseTime) { this.averageResponseTime = averageResponseTime; }
}


