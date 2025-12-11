package com.swiftaid.responder.dto;

public class TodayPerformanceResponse {
    private Long jobsDone;
    private Double earned;
    private Double avgTime;
    private Double rating;

    public TodayPerformanceResponse() {
    }

    public TodayPerformanceResponse(Long jobsDone, Double earned, Double avgTime, Double rating) {
        this.jobsDone = jobsDone;
        this.earned = earned;
        this.avgTime = avgTime;
        this.rating = rating;
    }

    // Getters
    public Long getJobsDone() { return jobsDone; }
    public Double getEarned() { return earned; }
    public Double getAvgTime() { return avgTime; }
    public Double getRating() { return rating; }

    // Setters
    public void setJobsDone(Long jobsDone) { this.jobsDone = jobsDone; }
    public void setEarned(Double earned) { this.earned = earned; }
    public void setAvgTime(Double avgTime) { this.avgTime = avgTime; }
    public void setRating(Double rating) { this.rating = rating; }
}


