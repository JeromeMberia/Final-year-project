package com.example.myshop;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProductDetailsActivity extends AppCompatActivity {

    EditText etRestockQuantity;
    EditText etRestockBuyingPrice;
    EditText etRestockSellingPrice;

    Button btnRestock, btnDelete;
    private int productId;

    TextView tvProductName;
    TextView tvQuantity;
    TextView tvBuyingPrice;
    TextView tvSellingPrice;
    TextView tvDateAdded;
    TextView tvLastRestock;

    ScrollView scrollContainer;

    KioskDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Bind views
        scrollContainer = findViewById(R.id.scrollContainer);

        etRestockQuantity = findViewById(R.id.etRestockQuantity);
        etRestockBuyingPrice = findViewById(R.id.etRestockBuyingPrice);
        etRestockSellingPrice = findViewById(R.id.etRestockSellingPrice);

        tvProductName = findViewById(R.id.tvProductName);
        tvQuantity = findViewById(R.id.tvQuantity);
        tvBuyingPrice = findViewById(R.id.tvBuyingPrice);
        tvSellingPrice = findViewById(R.id.tvSellingPrice);
        tvDateAdded = findViewById(R.id.tvDateAdded);
        tvLastRestock = findViewById(R.id.tvLastRestock);
        btnDelete = findViewById(R.id.btnDelete);
        btnRestock = findViewById(R.id.btnRestock);

        database = Room.databaseBuilder(
                getApplicationContext(),
                KioskDatabase.class,
                "KioskDB"
        ).allowMainThreadQueries().build();

        productId = getIntent().getIntExtra("productId", 0);

        loadProduct(productId);

        // Scroll the focused field into view above the keyboard
        etRestockQuantity.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) scrollToView(etRestockQuantity);
        });
        etRestockBuyingPrice.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) scrollToView(etRestockBuyingPrice);
        });
        etRestockSellingPrice.setOnFocusChangeListener((v, hasFocus) -> {
            // Scroll to the button here, so both the field AND btnRestock are visible
            if (hasFocus) scrollToView(btnRestock);
        });

        btnDelete.setOnClickListener(v -> {
            database.productDao().delete(productId);
            Toast.makeText(this, "Product deleted", Toast.LENGTH_SHORT).show();
            finish();
        });

        btnRestock.setOnClickListener(v -> restockProduct());
    }

    private void scrollToView(View view) {
        view.post(() -> {
            if (scrollContainer != null) {
                scrollContainer.smoothScrollTo(0, view.getTop());
            }
        });
    }

    private void restockProduct() {

        String quantity = etRestockQuantity.getText().toString().trim();
        String buying = etRestockBuyingPrice.getText().toString().trim();
        String selling = etRestockSellingPrice.getText().toString().trim();

        if (quantity.isEmpty()) {
            etRestockQuantity.setError("Enter quantity");
            return;
        }

        if (buying.isEmpty()) {
            etRestockBuyingPrice.setError("Enter buying price");
            return;
        }

        if (selling.isEmpty()) {
            etRestockSellingPrice.setError("Enter selling price");
            return;
        }

        int qty = Integer.parseInt(quantity);
        double buyPrice = Double.parseDouble(buying);
        double sellPrice = Double.parseDouble(selling);

        Product product = database.productDao().getProductById(productId);

        product.setProduct_quantity(product.getProduct_quantity() + qty);
        product.setProduct_buy_price(buyPrice);
        product.setProduct_selling_price(sellPrice);

        database.productDao().update(product);

        Restock restock = new Restock();
        restock.setRestock_product_id(productId);
        restock.setRestock_quantity_added(qty);
        restock.setRestock_buy_price(buyPrice);
        restock.setRestock_selling_price(sellPrice);
        restock.setRestock_date(System.currentTimeMillis());

        database.restockDao().insert(restock);

        Toast.makeText(this, "Product Restocked Successfully", Toast.LENGTH_SHORT).show();

        etRestockQuantity.setText("");
        etRestockBuyingPrice.setText("");
        etRestockSellingPrice.setText("");

        Intent intent = new Intent(ProductDetailsActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void loadProduct(int productId) {

        Product product = database.productDao().getProductById(productId);

        if (product == null) {
            return;
        }

        SimpleDateFormat displayFormatter = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

        tvProductName.setText(product.getProduct_name());
        tvQuantity.setText(String.valueOf(product.getProduct_quantity()));
        tvBuyingPrice.setText("Ksh " + product.getProduct_buy_price());
        tvSellingPrice.setText("Ksh " + product.getProduct_selling_price());

        long createdTime = product.getProduct_created_date();
        tvDateAdded.setText(displayFormatter.format(new Date(createdTime)));

        Restock restock = database.restockDao().getLastRestock(productId);
        if (restock != null) {
            long restockTime = restock.getRestock_date();
            tvLastRestock.setText(displayFormatter.format(new Date(restockTime)));
        } else {
            tvLastRestock.setText("Never Restocked");
        }
    }
}