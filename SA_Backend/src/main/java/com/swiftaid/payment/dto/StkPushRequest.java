package com.swiftaid.payment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class StkPushRequest {
    
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^254\\d{9}$", message = "Phone number must be in format 254XXXXXXXXX")
    private String phoneNumber;
    
    @Min(value = 1, message = "Amount must be greater than 0")
    private Integer amount;
    
    private String accountReference;
    
    private String transactionDesc;
    
    private Long emergencyId; // Link to emergency if payment is for emergency service

    public StkPushRequest() {
    }

    public StkPushRequest(String phoneNumber, Integer amount, String accountReference, String transactionDesc) {
        this.phoneNumber = phoneNumber;
        this.amount = amount;
        this.accountReference = accountReference;
        this.transactionDesc = transactionDesc;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public String getAccountReference() {
        return accountReference;
    }

    public void setAccountReference(String accountReference) {
        this.accountReference = accountReference;
    }

    public String getTransactionDesc() {
        return transactionDesc;
    }

    public void setTransactionDesc(String transactionDesc) {
        this.transactionDesc = transactionDesc;
    }

    public Long getEmergencyId() {
        return emergencyId;
    }

    public void setEmergencyId(Long emergencyId) {
        this.emergencyId = emergencyId;
    }
}

