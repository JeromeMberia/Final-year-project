package com.example.myshop;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "Sale_Item",
        foreignKeys = {
                @ForeignKey(
                        entity = Sale.class,
                        parentColumns = "Sale_id",
                        childColumns = "Sale_Item_sale_id",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Product.class,
                        parentColumns = "Product_id",
                        childColumns = "Sale_Item_product_id",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index("Sale_Item_sale_id"),
                @Index("Sale_Item_product_id")
        }
)
public class SaleItem {

    @PrimaryKey(autoGenerate = true)
    private int Sale_Item_id;

    private int Sale_Item_sale_id;

    private int Sale_Item_product_id;

    private int Sale_Item_quantity;

    private double Sale_Item_selling_price;

    private double Sale_Item_total;

    public SaleItem() {
    }

    public int getSale_Item_id() {
        return Sale_Item_id;
    }

    public void setSale_Item_id(int sale_Item_id) {
        Sale_Item_id = sale_Item_id;
    }

    public int getSale_Item_sale_id() {
        return Sale_Item_sale_id;
    }

    public void setSale_Item_sale_id(int sale_Item_sale_id) {
        Sale_Item_sale_id = sale_Item_sale_id;
    }

    public int getSale_Item_product_id() {
        return Sale_Item_product_id;
    }

    public void setSale_Item_product_id(int sale_Item_product_id) {
        Sale_Item_product_id = sale_Item_product_id;
    }

    public int getSale_Item_quantity() {
        return Sale_Item_quantity;
    }

    public void setSale_Item_quantity(int sale_Item_quantity) {
        Sale_Item_quantity = sale_Item_quantity;
    }

    public double getSale_Item_selling_price() {
        return Sale_Item_selling_price;
    }

    public void setSale_Item_selling_price(double sale_Item_selling_price) {
        Sale_Item_selling_price = sale_Item_selling_price;
    }

    public double getSale_Item_total() {
        return Sale_Item_total;
    }

    public void setSale_Item_total(double sale_Item_total) {
        Sale_Item_total = sale_Item_total;
    }
}
