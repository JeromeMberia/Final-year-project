package com.example.myshop;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class ShopDatabaseTest {

    private KioskDatabase db;
    private ProductDao productDao;
    private SaleDao saleDao;
    private SaleItemDao saleItemDao;
    private RestockDao restockDao;
    // Deleted ShopDao variable

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();

        db = Room.inMemoryDatabaseBuilder(context, KioskDatabase.class)
                .allowMainThreadQueries()
                .build();

        productDao = db.productDao();
        saleDao = db.saleDao();
        saleItemDao = db.saleItemDao();
        restockDao = db.restockDao();
        // Deleted db.shopDao() initialization
    }

    @After
    public void closeDb() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    public void testProductInsertAndSearch() {
        Product product = new Product();
        product.setProduct_name("Wireless Keyboard");
        product.setProduct_buy_price(15.00);
        product.setProduct_selling_price(30.00);
        product.setProduct_quantity(10);

        long insertedId = productDao.insert(product);

        Product fetchedProduct = productDao.getProductById((int) insertedId);
        Assert.assertNotNull(fetchedProduct);
        Assert.assertEquals("Wireless Keyboard", fetchedProduct.getProduct_name());

        List<Product> searchResults = productDao.searchProducts("Keyboard");
        Assert.assertEquals(1, searchResults.size());
    }

    @Test
    public void testSaleAndSaleItemFlow() {
        Product product = new Product();
        product.setProduct_name("Gaming Mouse");
        int productId = (int) productDao.insert(product);

        Sale sale = new Sale();
        sale.setSale_grand_total(25.00);
        sale.setSale_payment_method("M-Pesa");
        int saleId = (int) saleDao.insert(sale);

        SaleItem item = new SaleItem();
        item.setSale_Item_sale_id(saleId);
        item.setSale_Item_product_id(productId);
        item.setSale_Item_quantity(1);
        item.setSale_Item_selling_price(25.00);
        item.setSale_Item_total(25.00);
        saleItemDao.insert(item);

        List<SaleItem> itemsBySale = saleItemDao.getSaleItemsBySale(saleId);
        Assert.assertEquals(1, itemsBySale.size());
        Assert.assertEquals(productId, itemsBySale.get(0).getSale_Item_product_id());
    }

    @Test
    public void testCascadeDeleteOnProductRemoval() {
        Product product = new Product();
        product.setProduct_name("Temporary Item");
        int productId = (int) productDao.insert(product);

        Sale sale = new Sale();
        sale.setSale_grand_total(10.00);
        int saleId = (int) saleDao.insert(sale);

        SaleItem item = new SaleItem();
        item.setSale_Item_sale_id(saleId);
        item.setSale_Item_product_id(productId);
        saleItemDao.insert(item);

        Assert.assertEquals(1, saleItemDao.getAllSaleItems().size());

        productDao.delete(productId);

        List<SaleItem> remainingItems = saleItemDao.getAllSaleItems();
        Assert.assertEquals(0, remainingItems.size());
    }

    // Deleted testGlobalShopDaoAggregation method
}

