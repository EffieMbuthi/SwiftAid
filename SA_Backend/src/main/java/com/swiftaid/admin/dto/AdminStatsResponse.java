package com.swiftaid.admin.dto;

public class AdminStatsResponse {
    private Long totalUsers;
    private Long totalResponders;
    private Long verifiedResponders;
    private Long totalEmergencies;
    private Long pendingEmergencies;
    private Long inProgressEmergencies;
    private Long completedEmergencies;
    private Long todayEmergencies;
    private Double avgResponseTimeMinutes;

    public AdminStatsResponse() {
    }

    public AdminStatsResponse(Long totalUsers, Long totalResponders, Long verifiedResponders, Long totalEmergencies, Long pendingEmergencies, Long inProgressEmergencies, Long completedEmergencies, Long todayEmergencies, Double avgResponseTimeMinutes) {
        this.totalUsers = totalUsers;
        this.totalResponders = totalResponders;
        this.verifiedResponders = verifiedResponders;
        this.totalEmergencies = totalEmergencies;
        this.pendingEmergencies = pendingEmergencies;
        this.inProgressEmergencies = inProgressEmergencies;
        this.completedEmergencies = completedEmergencies;
        this.todayEmergencies = todayEmergencies;
        this.avgResponseTimeMinutes = avgResponseTimeMinutes;
    }

    // Getters
    public Long getTotalUsers() { return totalUsers; }
    public Long getTotalResponders() { return totalResponders; }
    public Long getVerifiedResponders() { return verifiedResponders; }
    public Long getTotalEmergencies() { return totalEmergencies; }
    public Long getPendingEmergencies() { return pendingEmergencies; }
    public Long getInProgressEmergencies() { return inProgressEmergencies; }
    public Long getCompletedEmergencies() { return completedEmergencies; }
    public Long getTodayEmergencies() { return todayEmergencies; }
    public Double getAvgResponseTimeMinutes() { return avgResponseTimeMinutes; }

    // Setters
    public void setTotalUsers(Long totalUsers) { this.totalUsers = totalUsers; }
    public void setTotalResponders(Long totalResponders) { this.totalResponders = totalResponders; }
    public void setVerifiedResponders(Long verifiedResponders) { this.verifiedResponders = verifiedResponders; }
    public void setTotalEmergencies(Long totalEmergencies) { this.totalEmergencies = totalEmergencies; }
    public void setPendingEmergencies(Long pendingEmergencies) { this.pendingEmergencies = pendingEmergencies; }
    public void setInProgressEmergencies(Long inProgressEmergencies) { this.inProgressEmergencies = inProgressEmergencies; }
    public void setCompletedEmergencies(Long completedEmergencies) { this.completedEmergencies = completedEmergencies; }
    public void setTodayEmergencies(Long todayEmergencies) { this.todayEmergencies = todayEmergencies; }
    public void setAvgResponseTimeMinutes(Double avgResponseTimeMinutes) { this.avgResponseTimeMinutes = avgResponseTimeMinutes; }
}


