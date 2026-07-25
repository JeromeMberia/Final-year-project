package com.example.myshop;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import java.util.List;

public class ViewStockActivity extends AppCompatActivity {

    EditText etSearchProduct;
    RecyclerView rvProducts;
    ProductAdapter adapter;
    List<Product> productList;
    KioskDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_stock);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etSearchProduct = findViewById(R.id.etSearchProduct);
        rvProducts = findViewById(R.id.rvProducts);

        // Intact local Room DB session builder parameters
        database = Room.databaseBuilder(
                        getApplicationContext(),
                        KioskDatabase.class,
                        "KioskDB")
                .allowMainThreadQueries()
                .build();

        rvProducts.setLayoutManager(new LinearLayoutManager(this));
        productList = database.productDao().getAllProducts();

        // Instantiate product row data mapper adapter
        adapter = new ProductAdapter(
                this,
                productList,
                product -> {
                    Intent intent = new Intent(ViewStockActivity.this, ProductDetailsActivity.class);
                    intent.putExtra("productId", product.getProduct_id());
                    startActivity(intent);
                });

        rvProducts.setAdapter(adapter);

        // Real-time stock search handler filtering implementation
        etSearchProduct.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                List<Product> filteredList;

                if (query.isEmpty()) {
                    // Reset to complete list automatically when search text gets cleared
                    filteredList = database.productDao().getAllProducts();
                } else {
                    // Match pattern string queries across database tables
                    filteredList = database.productDao().searchProducts("%" + query + "%");
                }

                // Refresh list display with updated rows
                adapter.setProductList(filteredList);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
}
