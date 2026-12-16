package com.labourproject.project.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public class QuoteRequest {

    @Positive(message = "Quoted price must be greater than zero")
    private double quotedPrice;

    @NotBlank(message = "Quote message is required")
    private String message;

    
    public QuoteRequest() {}


    public double getQuotedPrice() { return quotedPrice; }
    public void setQuotedPrice(double quotedPrice) {
        this.quotedPrice = quotedPrice;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    @Override
    public String toString() {
        return "QuoteRequest{" +
                "quotedPrice=" + quotedPrice +
                ", message='" + message + '\'' +
                '}';
    }
}