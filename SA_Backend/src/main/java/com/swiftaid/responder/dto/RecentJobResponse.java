package com.swiftaid.responder.dto;

public class RecentJobResponse {
    private String jobId;
    private String patientName;
    private Long hoursAgo;
    private Double amount;
    private String paymentStatus;
    private String jobStatus;

    public RecentJobResponse() {
    }

    public RecentJobResponse(String jobId, String patientName, Long hoursAgo,
                            Double amount, String paymentStatus, String jobStatus) {
        this.jobId = jobId;
        this.patientName = patientName;
        this.hoursAgo = hoursAgo;
        this.amount = amount;
        this.paymentStatus = paymentStatus;
        this.jobStatus = jobStatus;
    }

    // Getters
    public String getJobId() { return jobId; }
    public String getPatientName() { return patientName; }
    public Long getHoursAgo() { return hoursAgo; }
    public Double getAmount() { return amount; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getJobStatus() { return jobStatus; }

    // Setters
    public void setJobId(String jobId) { this.jobId = jobId; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public void setHoursAgo(Long hoursAgo) { this.hoursAgo = hoursAgo; }
    public void setAmount(Double amount) { this.amount = amount; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setJobStatus(String jobStatus) { this.jobStatus = jobStatus; }
}


