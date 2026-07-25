package com.example.myshop;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Sale")
public class Sale {
    @PrimaryKey(autoGenerate = true)
    private int Sale_id;

    private double Sale_grand_total;

    private String Sale_payment_method;

    private long Sale_date;

    public Sale() {
    }

    public int getSale_id() {
        return Sale_id;
    }

    public void setSale_id(int sale_id) {
        Sale_id = sale_id;
    }

    public double getSale_grand_total() {
        return Sale_grand_total;
    }

    public void setSale_grand_total(double sale_grand_total) {
        Sale_grand_total = sale_grand_total;
    }

    public String getSale_payment_method() {
        return Sale_payment_method;
    }

    public void setSale_payment_method(String sale_payment_method) {
        Sale_payment_method = sale_payment_method;
    }

    public long getSale_date() {
        return Sale_date;
    }

    public void setSale_date(long sale_date) {
        Sale_date = sale_date;
    }
}
