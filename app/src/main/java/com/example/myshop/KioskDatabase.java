package com.example.myshop;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(
        entities = {
                Product.class,
                Restock.class,
                Sale.class,
                SaleItem.class
        },
        version = 1,
        exportSchema = false
)
public abstract class KioskDatabase extends RoomDatabase {

    public abstract ProductDao productDao();

    public abstract RestockDao restockDao();

    public abstract SaleDao saleDao();

    public abstract SaleItemDao saleItemDao();
}