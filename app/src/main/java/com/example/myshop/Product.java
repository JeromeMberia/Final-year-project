package com.example.myshop;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Product")
public class Product {

    @PrimaryKey(autoGenerate = true)
    private int Product_id;

    private String Product_name;

    private int Product_quantity;

    private double Product_buy_price;

    private double Product_selling_price;

    private long Product_created_date;


    public Product() {
    }


    public int getProduct_id() {
        return Product_id;
    }

    public void setProduct_id(int product_id) {
        Product_id = product_id;
    }

    public String getProduct_name() {
        return Product_name;
    }

    public void setProduct_name(String product_name) {
        Product_name = product_name;
    }

    public int getProduct_quantity() {
        return Product_quantity;
    }

    public void setProduct_quantity(int product_quantity) {
        Product_quantity = product_quantity;
    }

    public double getProduct_buy_price() {
        return Product_buy_price;
    }

    public void setProduct_buy_price(double product_buy_price) {
        Product_buy_price = product_buy_price;
    }

    public double getProduct_selling_price() {
        return Product_selling_price;
    }

    public void setProduct_selling_price(double product_selling_price) {
        Product_selling_price = product_selling_price;
    }

    public long getProduct_created_date() {
        return Product_created_date;
    }

    public void setProduct_created_date(long product_created_date) {
        Product_created_date = product_created_date;
    }
}
