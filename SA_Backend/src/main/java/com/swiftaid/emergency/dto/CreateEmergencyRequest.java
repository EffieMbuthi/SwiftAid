package com.swiftaid.emergency.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CreateEmergencyRequest {
    @NotBlank(message = "Emergency type is required. Must be: fire, police, medical, accident, personal safety, or other")
    private String emergencyType;

    private String description;

    @NotNull(message = "Latitude is required")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    private Double longitude;

    // Constructors
    public CreateEmergencyRequest() {
    }

    public CreateEmergencyRequest(String emergencyType, String description, Double latitude, Double longitude) {
        this.emergencyType = emergencyType;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters
    public String getEmergencyType() {
        return emergencyType;
    }

    public String getDescription() {
        return description;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    // Setters
    public void setEmergencyType(String emergencyType) {
        this.emergencyType = emergencyType;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }
}

