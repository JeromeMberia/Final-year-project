package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ShopDao {
    @Query("SELECT * FROM Product")
    List<Product> getAllProducts();

    @Query("SELECT * FROM Restock")
    List<Restock> getAllRestocks();

    @Query("SELECT * FROM Sale")
    List<Sale> getAllSales();

    @Query("SELECT * FROM Sale_Item")
    List<SaleItem> getAllSaleItems();
}

