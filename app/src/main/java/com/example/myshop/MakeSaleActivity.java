package com.example.myshop;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MakeSaleActivity extends AppCompatActivity {

    AutoCompleteTextView actProduct;
    EditText etSaleQuantity;
    RadioGroup rgPayment;
    RadioButton rbCash, rbMpesa;
    Button btnAddItem, btnCompleteSale;
    TextView tvGrandTotal;
    RecyclerView rvOrder;

    KioskDatabase database;

    List<Product> productList;
    List<OrderItem> orderList;

    OrderAdapter adapter;
    double grandTotal = 0;
    Product selectedProduct = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_make_sale);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Bind all UI Views
        actProduct = findViewById(R.id.actProduct);
        etSaleQuantity = findViewById(R.id.etSaleQuantity);
        rgPayment = findViewById(R.id.rgPayment);
        rbCash = findViewById(R.id.rbCash);
        rbMpesa = findViewById(R.id.rbMpesa);
        btnAddItem = findViewById(R.id.btnAddItem);
        btnCompleteSale = findViewById(R.id.btnCompleteSale);
        tvGrandTotal = findViewById(R.id.tvGrandTotal);
        rvOrder = findViewById(R.id.rvOrder);

        // Initialize local database connection
        database = Room.databaseBuilder(
                getApplicationContext(),
                KioskDatabase.class,
                "KioskDB"
        ).allowMainThreadQueries().build();

        productList = database.productDao().getAllProducts();
        orderList = new ArrayList<>();

        setupAutoComplete();
        setupRecyclerView();

        btnAddItem.setOnClickListener(v -> addItemToOrder());

        // FIXED: Fully closed lambda implementation block for the cart deletion listener
        adapter = new OrderAdapter(this, orderList, position -> {
            grandTotal -= orderList.get(position).getTotalPrice();
            orderList.remove(position);
            adapter.notifyDataSetChanged();
            updateTotal();
        });

        rvOrder.setAdapter(adapter);
        btnCompleteSale.setOnClickListener(v -> onCompleteSaleClicked());
    }


    private void onCompleteSaleClicked() {
        if (orderList.isEmpty()) {
            Toast.makeText(this, "No items in order", Toast.LENGTH_SHORT).show();
            return;
        }
        if (rbMpesa.isChecked()) {
            promptForPhoneAndPay();
        } else {
            completeSale();
        }
    }

    private void promptForPhoneAndPay() {
        EditText input = new EditText(this);
        input.setHint("2547XXXXXXXX");

        new AlertDialog.Builder(this)
                .setTitle("Enter M-Pesa Number")
                .setView(input)
                .setPositiveButton("Send", (dialog, which) -> {
                    String phone = input.getText().toString().trim();
                    if (phone.isEmpty()) {
                        Toast.makeText(this, "Enter a phone number", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    sendStkPush(phone);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendStkPush(String phoneNumber) {
        ApiService api = RetrofitClient.getInstance().create(ApiService.class);
        StkPushRequest request = new StkPushRequest(phoneNumber, grandTotal);

        Toast.makeText(this, "Sending STK push...", Toast.LENGTH_SHORT).show();

        api.stkPush(request).enqueue(new Callback<StkPushResponse>() {
            @Override
            public void onResponse(Call<StkPushResponse> call, Response<StkPushResponse> res) {
                if (res.isSuccessful() && res.body() != null && res.body().isSuccess()) {
                    Toast.makeText(MakeSaleActivity.this,
                            "STK push sent. Ask customer to enter PIN.", Toast.LENGTH_LONG).show();
                    completeSale();
                } else {
                    Toast.makeText(MakeSaleActivity.this,
                            "Payment request failed", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<StkPushResponse> call, Throwable t) {
                Toast.makeText(MakeSaleActivity.this,
                        "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupAutoComplete() {
        String[] productNames = new String[productList.size()];

        for (int i = 0; i < productList.size(); i++) {
            productNames[i] = productList.get(i).getProduct_name();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                productNames
        );

        actProduct.setAdapter(adapter);

        actProduct.setOnItemClickListener((parent, view, position, id) -> {
            String name = parent.getItemAtPosition(position).toString();

            for (Product p : productList) {
                if (p.getProduct_name().equals(name)) {
                    selectedProduct = p;
                    break;
                }
            }
        });
    }

    private void addItemToOrder() {
        if (selectedProduct == null) {
            Toast.makeText(this, "Select product", Toast.LENGTH_SHORT).show();
            return;
        }

        String qtyStr = etSaleQuantity.getText().toString().trim();

        if (qtyStr.isEmpty()) {
            etSaleQuantity.setError("Enter quantity");
            return;
        }

        int qty = Integer.parseInt(qtyStr);

        // Verification checks to make sure stock limits are respected
        if (qty <= 0) {
            etSaleQuantity.setError("Quantity must be greater than 0");
            return;
        }

        if (qty > selectedProduct.getProduct_quantity()) {
            Toast.makeText(this, "Not enough stock. Available: " + selectedProduct.getProduct_quantity(), Toast.LENGTH_SHORT).show();
            return;
        }

        double total = qty * selectedProduct.getProduct_selling_price();
        OrderItem item = new OrderItem(selectedProduct, qty, total);

        orderList.add(item);
        grandTotal += total;

        adapter.notifyDataSetChanged();
        updateTotal();

        // Clear entry variables for next input cycles
        etSaleQuantity.setText("");
        actProduct.setText("");
        selectedProduct = null;
    }

    // Standardized monetary data layout formatting
    private void updateTotal() {
        tvGrandTotal.setText(String.format(Locale.getDefault(), "Ksh %.2f", grandTotal));
    }

    private void setupRecyclerView() {
        rvOrder.setLayoutManager(new LinearLayoutManager(this));
    }

    private void completeSale() {
        if (orderList.isEmpty()) {
            Toast.makeText(this, "No items in order", Toast.LENGTH_SHORT).show();
            return;
        }

        String paymentMethod = rbCash.isChecked() ? "Cash" : "M-Pesa";

        // 1. Save core Sale instance
        Sale sale = new Sale();
        sale.setSale_grand_total(grandTotal);
        sale.setSale_payment_method(paymentMethod);
        sale.setSale_date(System.currentTimeMillis());

        long saleId = database.saleDao().insert(sale);

        // 2. Loop through cart items to write to database and update stock logs
        for (OrderItem item : orderList) {
            Product product = item.getProduct();

            SaleItem saleItem = new SaleItem();
            saleItem.setSale_Item_sale_id((int) saleId);
            saleItem.setSale_Item_product_id(product.getProduct_id());
            saleItem.setSale_Item_quantity(item.getQuantity());
            saleItem.setSale_Item_selling_price(product.getProduct_selling_price());
            saleItem.setSale_Item_total(item.getTotalPrice());

            database.saleItemDao().insert(saleItem);

            // Deduct sold quantities from stock records
            product.setProduct_quantity(product.getProduct_quantity() - item.getQuantity());
            database.productDao().update(product);
        }

        // 3. Clear cart variables and refresh UI screens
        orderList.clear();
        grandTotal = 0;

        adapter.notifyDataSetChanged();
        updateTotal();

        actProduct.setText("");
        etSaleQuantity.setText("");
        selectedProduct = null;

        Toast.makeText(this, "Sale completed successfully", Toast.LENGTH_SHORT).show();
    }
}
