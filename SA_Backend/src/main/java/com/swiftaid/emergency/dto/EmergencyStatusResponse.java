package com.swiftaid.emergency.dto;

public class EmergencyStatusResponse {
    private Long id;
    private String status;
    private Double latitude;
    private Double longitude;
    private String responderName;
    private String responderPhone;
    private String responderEmail;
    private Double responderLatitude;
    private Double responderLongitude;
    private boolean hasResponder;
    private Long assignmentId;
    private Long responderId;

    public EmergencyStatusResponse() {
    }

    public EmergencyStatusResponse(Long id, String status, Double latitude, Double longitude,
                                  String responderName, String responderPhone, String responderEmail,
                                  Double responderLatitude, Double responderLongitude, boolean hasResponder, Long assignmentId, Long responderId) {
        this.id = id;
        this.status = status;
        this.latitude = latitude;
        this.longitude = longitude;
        this.responderName = responderName;
        this.responderPhone = responderPhone;
        this.responderEmail = responderEmail;
        this.responderLatitude = responderLatitude;
        this.responderLongitude = responderLongitude;
        this.hasResponder = hasResponder;
        this.assignmentId = assignmentId;
        this.responderId = responderId;
    }

    // Getters
    public Long getId() { return id; }
    public String getStatus() { return status; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getResponderName() { return responderName; }
    public String getResponderPhone() { return responderPhone; }
    public String getResponderEmail() { return responderEmail; }
    public Double getResponderLatitude() { return responderLatitude; }
    public Double getResponderLongitude() { return responderLongitude; }
    public boolean isHasResponder() { return hasResponder; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setStatus(String status) { this.status = status; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public void setResponderName(String responderName) { this.responderName = responderName; }
    public void setResponderPhone(String responderPhone) { this.responderPhone = responderPhone; }
    public void setResponderEmail(String responderEmail) { this.responderEmail = responderEmail; }
    public void setResponderLatitude(Double responderLatitude) { this.responderLatitude = responderLatitude; }
    public void setResponderLongitude(Double responderLongitude) { this.responderLongitude = responderLongitude; }
    public void setHasResponder(boolean hasResponder) { this.hasResponder = hasResponder; }
    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }
    public Long getResponderId() { return responderId; }
    public void setResponderId(Long responderId) { this.responderId = responderId; }
}


