package com.swiftaid.contact.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CreateContactRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[+]?[(]?[0-9]{1,4}[)]?[-\\s.]?[(]?[0-9]{1,4}[)]?[-\\s.]?[0-9]{1,9}$", 
             message = "Invalid phone number format. Please enter a valid phone number.")
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    private String relationship;

    // Constructors
    public CreateContactRequest() {
    }

    public CreateContactRequest(String fullName, String phone, String email, String relationship) {
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.relationship = relationship;
    }

    // Getters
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

    // Setters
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
}


