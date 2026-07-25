package com.example.myshop;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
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

    private Product currentProduct;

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

        Button testButton = findViewById(R.id.btnRestock);

        if (testButton == null) {
            Toast.makeText(this, "btnRestock NOT FOUND", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "btnRestock FOUND", Toast.LENGTH_LONG).show();
        }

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

        // 1. Initialize the views (Place this where you initialize other findViews)
        tvDateAdded = findViewById(R.id.tvDateAdded);
        tvLastRestock = findViewById(R.id.tvLastRestock);



        productId = getIntent().getIntExtra("productId", 0);

        loadProduct(productId);

        btnDelete.setOnClickListener(v -> {

            database.productDao().delete(productId);

            Toast.makeText(this, "Product deleted", Toast.LENGTH_SHORT).show();

            finish();
        });

        btnRestock.setOnClickListener(v -> {

            restockProduct();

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

        productId = getIntent().getIntExtra("productId", 0);

        loadProduct(productId);

        etRestockQuantity.setText("");
        etRestockBuyingPrice.setText("");
        etRestockSellingPrice.setText("");

        android.content.Intent intent = new android.content.Intent(ProductDetailsActivity.this, MainActivity.class);
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void loadProduct(int productId) {

        Product product = database.productDao().getProductById(productId);

        SimpleDateFormat displayFormatter = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());



        if (product == null) {
            return;
        }

        tvProductName.setText(product.getProduct_name());
        tvQuantity.setText(String.valueOf(product.getProduct_quantity()));
        tvBuyingPrice.setText("Ksh " + product.getProduct_buy_price());
        tvSellingPrice.setText("Ksh " + product.getProduct_selling_price());

        long createdTime = product.getProduct_created_date();
        tvDateAdded.setText(displayFormatter.format(new Date(createdTime)));





        Restock restock = database.restockDao().getLastRestock(productId);
        if (restock != null) {
            // 1. Define the display format pattern
            displayFormatter = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

            // 2. Extract the long timestamp and format it directly to the view
            long restockTime = restock.getRestock_date();
            tvLastRestock.setText(displayFormatter.format(new Date(restockTime)));
        } else {
            // UX Fallback if the product has never been restocked yet
            tvLastRestock.setText("Never Restocked");
        }
    }
}