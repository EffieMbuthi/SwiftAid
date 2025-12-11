package com.swiftaid.responder.dto;

public class ActiveEmergencyResponse {
    private Long id;
    private String patientName;
    private String description;
    private Double latitude;
    private Double longitude;
    private Long minutesAgo;
    private String priority;
    private Double payment;

    public ActiveEmergencyResponse() {
    }

    public ActiveEmergencyResponse(Long id, String patientName, String description, 
                                   Double latitude, Double longitude, Long minutesAgo,
                                   String priority, Double payment) {
        this.id = id;
        this.patientName = patientName;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.minutesAgo = minutesAgo;
        this.priority = priority;
        this.payment = payment;
    }

    // Getters
    public Long getId() { return id; }
    public String getPatientName() { return patientName; }
    public String getDescription() { return description; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Long getMinutesAgo() { return minutesAgo; }
    public String getPriority() { return priority; }
    public Double getPayment() { return payment; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public void setDescription(String description) { this.description = description; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public void setMinutesAgo(Long minutesAgo) { this.minutesAgo = minutesAgo; }
    public void setPriority(String priority) { this.priority = priority; }
    public void setPayment(Double payment) { this.payment = payment; }
}


