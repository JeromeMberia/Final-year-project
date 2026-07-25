package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SaleDao {

    @Insert
    long insert(Sale sale);

    @Update
    void update(Sale sale);

    @Delete
    void delete(Sale sale);

    @Query("SELECT * FROM Sale ORDER BY Sale_date DESC")
    List<Sale> getAllSales();

    @Query("SELECT * FROM Sale WHERE Sale_id = :saleId")
    Sale getSaleById(int saleId);
}
