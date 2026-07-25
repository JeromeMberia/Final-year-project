package com.example.myshop;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SaleDetailsActivity extends AppCompatActivity {

    // Declared updated layout view objects
    TextView tvSaleTotal, tvSaleItems, tvSaleReceiptId, tvSaleDate, tvSalePaymentMethod;
    KioskDatabase database;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sale_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSaleTotal = findViewById(R.id.tvSaleTotal);
        tvSaleItems = findViewById(R.id.tvSaleItems);
        tvSaleReceiptId = findViewById(R.id.tvSaleReceiptId);
        tvSaleDate = findViewById(R.id.tvSaleDate);
        tvSalePaymentMethod = findViewById(R.id.tvSalePaymentMethod);

        database = Room.databaseBuilder(
                getApplicationContext(),
                KioskDatabase.class,
                "KioskDB"
        ).allowMainThreadQueries().build();

        int saleId = getIntent().getIntExtra("saleId", 0);

        Sale sale = database.saleDao().getSaleById(saleId);
        List<SaleItem> items = database.saleItemDao().getItemsForSale(saleId);

        if (sale != null) {
            // Populate descriptive transaction variables
            tvSaleReceiptId.setText("Receipt ID: #" + sale.getSale_id());
            tvSalePaymentMethod.setText("Payment Mode: " + sale.getSale_payment_method());
            tvSaleTotal.setText("Total Amount: Ksh " + String.format(Locale.getDefault(), "%.2f", sale.getSale_grand_total()));

            // Format time stamp neatly into a human-readable string
            String humanReadableDate = dateFormat.format(new Date(sale.getSale_date()));
            tvSaleDate.setText("Transaction Date: " + humanReadableDate);
        }

        StringBuilder sb = new StringBuilder();

        for (SaleItem item : items) {
            Product product = database.productDao().getProductById(item.getSale_Item_product_id());

            if (product != null) {
                // Generates formatted text entries with clear space layouts
                sb.append("•  ")
                        .append(product.getProduct_name())
                        .append("\n    ")
                        .append(item.getSale_Item_quantity())
                        .append(" pcs × Ksh ")
                        .append(String.format(Locale.getDefault(), "%.2f", item.getSale_Item_selling_price()))
                        .append(" = Ksh ")
                        .append(String.format(Locale.getDefault(), "%.2f", item.getSale_Item_total()))
                        .append("\n\n");
            }
        }

        // Strip the trailing dual newlines for clean padding alignments
        if (sb.length() > 2) {
            sb.setLength(sb.length() - 2);
        }

        tvSaleItems.setText(sb.length() > 0 ? sb.toString() : "No items listed inside this invoice transaction.");
    }
}
