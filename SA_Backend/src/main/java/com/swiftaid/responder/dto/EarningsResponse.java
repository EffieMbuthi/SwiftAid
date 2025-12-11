package com.swiftaid.responder.dto;

import java.util.List;

public class EarningsResponse {
    private Double totalEarnings;
    private List<RecentJobResponse> recentJobs;

    public EarningsResponse() {
    }

    public EarningsResponse(Double totalEarnings, List<RecentJobResponse> recentJobs) {
        this.totalEarnings = totalEarnings;
        this.recentJobs = recentJobs;
    }

    // Getters
    public Double getTotalEarnings() { return totalEarnings; }
    public List<RecentJobResponse> getRecentJobs() { return recentJobs; }

    // Setters
    public void setTotalEarnings(Double totalEarnings) { this.totalEarnings = totalEarnings; }
    public void setRecentJobs(List<RecentJobResponse> recentJobs) { this.recentJobs = recentJobs; }
}


