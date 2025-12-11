package com.swiftaid.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MpesaConfig {
    
    @Value("${mpesa.consumer-key}")
    private String consumerKey;
    
    @Value("${mpesa.consumer-secret}")
    private String consumerSecret;
    
    @Value("${mpesa.shortcode}")
    private String shortcode;
    
    @Value("${mpesa.passkey}")
    private String passkey;
    
    @Value("${mpesa.callback-url}")
    private String callbackUrl;
    
    @Value("${mpesa.stk-url}")
    private String stkUrl;
    
    @Value("${mpesa.token-url}")
    private String tokenUrl;

    public String getConsumerKey() {
        return consumerKey;
    }

    public String getConsumerSecret() {
        return consumerSecret;
    }

    public String getShortcode() {
        return shortcode;
    }

    public String getPasskey() {
        return passkey;
    }

    public String getCallbackUrl() {
        return callbackUrl;
    }

    public String getStkUrl() {
        return stkUrl;
    }

    public String getTokenUrl() {
        return tokenUrl;
    }
}

