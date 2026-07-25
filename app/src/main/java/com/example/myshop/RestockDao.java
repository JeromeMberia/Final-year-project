package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface RestockDao {

    @Insert
    void insert(Restock restock);

    @Update
    void update(Restock restock);

    @Delete
    void delete(Restock restock);

    @Query("SELECT * FROM Restock")
    List<Restock> getAllRestocks();

    @Query("SELECT * FROM Restock WHERE Restock_product_id = :productId ORDER BY Restock_date DESC")
    List<Restock> getRestocksByProduct(int productId);

    @Query("SELECT * FROM Restock WHERE Restock_product_id = :productId ORDER BY Restock_date DESC LIMIT 1")
    Restock getLastRestock(int productId);
}
