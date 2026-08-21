package com.example.myshop;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;

public class AddProductActivity extends AppCompatActivity {

    private EditText etProductName, etQuantity, etBuyingPrice, etSellingPrice;
    private Button btnSaveProduct;

    private ImageButton btnBack;

    private KioskDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_product);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etProductName = findViewById(R.id.etProductName);
        etQuantity = findViewById(R.id.etQuantity);
        etBuyingPrice = findViewById(R.id.etBuyingPrice);
        etSellingPrice = findViewById(R.id.etSellingPrice);

        btnSaveProduct = findViewById(R.id.btnSaveProduct);

        database = Room.databaseBuilder(
                getApplicationContext(),
                KioskDatabase.class,
                "KioskDB"
        ).allowMainThreadQueries().build();

        btnSaveProduct.setOnClickListener(view -> saveProduct());

        btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());
    }

    private void saveProduct() {

        String name = etProductName.getText().toString().trim();
        String quantity = etQuantity.getText().toString().trim();
        String buyingPrice = etBuyingPrice.getText().toString().trim();
        String sellingPrice = etSellingPrice.getText().toString().trim();

        if (name.isEmpty()) {
            etProductName.setError("Enter product name");
            etProductName.requestFocus();
            return;
        }

        if (quantity.isEmpty()) {
            etQuantity.setError("Enter quantity");
            etQuantity.requestFocus();
            return;
        }

        if (buyingPrice.isEmpty()) {
            etBuyingPrice.setError("Enter buying price");
            etBuyingPrice.requestFocus();
            return;
        }

        if (sellingPrice.isEmpty()) {
            etSellingPrice.setError("Enter selling price");
            etSellingPrice.requestFocus();
            return;
        }

        int qty = Integer.parseInt(quantity);
        double buyPrice = Double.parseDouble(buyingPrice);
        double sellPrice = Double.parseDouble(sellingPrice);

        Product product = new Product();

        product.setProduct_name(name);
        product.setProduct_quantity(qty);
        product.setProduct_buy_price(buyPrice);
        product.setProduct_selling_price(sellPrice);
        product.setProduct_created_date(System.currentTimeMillis());

        // Insert product and get its generated ID
        long productId = database.productDao().insert(product);

        // Create the first restock record
        Restock restock = new Restock();
        restock.setRestock_product_id((int) productId);
        restock.setRestock_quantity_added(qty);
        restock.setRestock_buy_price(buyPrice);
        restock.setRestock_selling_price(sellPrice);
        restock.setRestock_date(System.currentTimeMillis());

        database.restockDao().insert(restock);

        Toast.makeText(this, "Product Saved Successfully", Toast.LENGTH_SHORT).show();

        clearFields();
    }
    private void clearFields() {

        etProductName.setText("");
        etQuantity.setText("");
        etBuyingPrice.setText("");
        etSellingPrice.setText("");

        etProductName.requestFocus();
    }
}