package com.example.myshop;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import java.util.List;


public class ViewSalesActivity extends AppCompatActivity {

    RecyclerView rvSales;
    KioskDatabase database;
    List<Sale> saleList;
    SaleAdapter adapter;

    ImageButton btnBack;

    @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            EdgeToEdge.enable(this);
            setContentView(R.layout.activity_view_sales);
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
            rvSales = findViewById(R.id.rvSales);

            database = Room.databaseBuilder(
                    getApplicationContext(),
                    KioskDatabase.class,
                    "KioskDB"
            ).allowMainThreadQueries().build();

            saleList = database.saleDao().getAllSales();

            adapter = new SaleAdapter(this, saleList, sale -> {

                Intent intent = new Intent(
                        ViewSalesActivity.this,
                        SaleDetailsActivity.class
                );

                intent.putExtra("saleId", sale.getSale_id());

                Toast.makeText(getApplicationContext(), "Sale ID: " + sale.getSale_id(), Toast.LENGTH_SHORT).show();

                startActivity(intent);
            });
            btnBack = findViewById(R.id.btnBack);
            btnBack.setOnClickListener(v -> {
                // Modern UI back invocation handling
                getOnBackPressedDispatcher().onBackPressed();
            });
            rvSales.setLayoutManager(new LinearLayoutManager(this));
            rvSales.setAdapter(adapter);
        }
}