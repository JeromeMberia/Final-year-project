package com.example.myshop;

public class StkPushRequest {
    private String phoneNumber;
    private double amount;

    public StkPushRequest(String phoneNumber, double amount) {
        this.phoneNumber = phoneNumber;
        this.amount = amount;
    }
}