package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SaleItemDao {

    @Insert
    void insert(SaleItem saleItem);

    @Update
    void update(SaleItem saleItem);

    @Delete
    void delete(SaleItem saleItem);

    @Query("SELECT * FROM Sale_Item")
    List<SaleItem> getAllSaleItems();

    @Query("SELECT * FROM Sale_Item WHERE Sale_Item_sale_id = :saleId")
    List<SaleItem> getSaleItemsBySale(int saleId);

    @Query("SELECT * FROM Sale_Item WHERE Sale_Item_product_id = :productId")
    List<SaleItem> getSaleItemsByProduct(int productId);

    @Query("SELECT * FROM Sale_Item WHERE Sale_Item_sale_id = :saleId")
    List<SaleItem> getItemsForSale(int saleId);
}
