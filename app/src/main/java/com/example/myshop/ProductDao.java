package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ProductDao {

    @Insert
    long insert(Product product);

    @Update
    void update(Product product);

    @Query("DELETE FROM Product WHERE Product_id = :productId")
    void delete(int productId);

    @Delete
    void delete(Product product);

    @Query("SELECT * FROM Product")
    List<Product> getAllProducts();

    @Query("SELECT * FROM Product WHERE Product_id = :productId AND Product_created_date BETWEEN :startDateAndHourMilli AND :endDateAndHourMilli ORDER BY Product_created_date DESC")
    List<Product> getProductsByDateRange(int productId, long startDateAndHourMilli, long endDateAndHourMilli);


    @Query("SELECT * FROM Product WHERE Product_name LIKE '%' || :search || '%'")
    List<Product> searchProducts(String search);

    @Query("SELECT * FROM Product WHERE Product_id = :productId")
    Product getProductById(int productId);

    @Query("SELECT * FROM Product WHERE Product_name = :productName")
    Product getProductByName(String productName);

    @Query("SELECT * FROM Product WHERE Product_quantity = 0")
    List<Product> getOutOfStockProducts();

}
