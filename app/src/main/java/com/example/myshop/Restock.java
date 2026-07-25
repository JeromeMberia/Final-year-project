package com.example.myshop;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "Restock",
        foreignKeys = @ForeignKey(
                entity = Product.class,
                parentColumns = "Product_id",
                childColumns = "Restock_product_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("Restock_product_id")}
)
public class Restock {
    @PrimaryKey(autoGenerate = true)
    private int Restock_id;

    private int Restock_product_id;

    private int Restock_quantity_added;

    private double Restock_buy_price;

    private double Restock_selling_price;

    private long Restock_date;

    public Restock() {
    }

    public int getRestock_id() {
        return Restock_id;
    }

    public void setRestock_id(int restock_id) {
        Restock_id = restock_id;
    }

    public int getRestock_product_id() {
        return Restock_product_id;
    }

    public void setRestock_product_id(int restock_product_id) {
        Restock_product_id = restock_product_id;
    }

    public int getRestock_quantity_added() {
        return Restock_quantity_added;
    }

    public void setRestock_quantity_added(int restock_quantity_added) {
        Restock_quantity_added = restock_quantity_added;
    }

    public double getRestock_buy_price() {
        return Restock_buy_price;
    }

    public void setRestock_buy_price(double restock_buy_price) {
        Restock_buy_price = restock_buy_price;
    }

    public double getRestock_selling_price() {
        return Restock_selling_price;
    }

    public void setRestock_selling_price(double restock_selling_price) {
        Restock_selling_price = restock_selling_price;
    }

    public long getRestock_date() {
        return Restock_date;
    }

    public void setRestock_date(long restock_date) {
        Restock_date = restock_date;
    }
}
