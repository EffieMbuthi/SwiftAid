package com.swiftaid.contact.dto;

import java.time.LocalDateTime;

public class ContactResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String email;
    private String relationship;
    private LocalDateTime createdAt;

    // Constructors
    public ContactResponse() {
    }

    public ContactResponse(Long id, String fullName, String phone, String email, String relationship, LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.relationship = relationship;
        this.createdAt = createdAt;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getRelationship() {
        return relationship;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Setters
    public void setId(Long id) {
        this.id = id;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


