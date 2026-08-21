package com.example.myshop;

public class StkPushResponse {
    private String MerchantRequestID;
    private String CheckoutRequestID;
    private String ResponseCode;
    private String ResponseDescription;
    private String CustomerMessage;
    private String error; // present if your backend returned a 500

    public String getResponseCode() { return ResponseCode; }
    public String getCustomerMessage() { return CustomerMessage; }
    public String getError() { return error; }
}