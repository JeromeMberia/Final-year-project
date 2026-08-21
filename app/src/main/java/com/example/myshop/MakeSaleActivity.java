package com.example.myshop;

import android.content.Intent;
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

public class MakeSaleActivity extends AppCompatActivity {

    com.google.android.material.textfield.TextInputLayout tilPhone;
    EditText etPhoneNumber;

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
        btnCompleteSale.setOnClickListener(v -> completeSale());

        tilPhone = findViewById(R.id.tilPhone);
        etPhoneNumber = findViewById(R.id.etPhoneNumber);

        rgPayment.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isMpesa = checkedId == R.id.rbMpesa;
            tilPhone.setVisibility(isMpesa ? android.view.View.VISIBLE : android.view.View.GONE);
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

        if (rbMpesa.isChecked()) {
            String phone = normalizePhoneNumber(etPhoneNumber.getText().toString().trim());
            if (phone == null) {
                etPhoneNumber.setError("Enter a valid Safaricom number");
                return;
            }
            btnCompleteSale.setEnabled(false); // prevent double taps while STK push is in flight
            triggerStkPush(phone, grandTotal);
        } else {
            finalizeSale("Cash");
        }
    }

    private String normalizePhoneNumber(String raw) {
        raw = raw.replaceAll("[^0-9]", "");
        if (raw.startsWith("0") && raw.length() == 10) {
            return "254" + raw.substring(1);
        }
        if (raw.startsWith("254") && raw.length() == 12) {
            return raw;
        }
        if (raw.startsWith("7") && raw.length() == 9) {
            return "254" + raw;
        }
        return null;
    }

    private void triggerStkPush(String phone, double amount) {
        MpesaApi api = RetrofitClient.getInstance().create(MpesaApi.class);
        StkPushRequest request = new StkPushRequest(phone, amount);

        api.stkPush(request).enqueue(new retrofit2.Callback<StkPushResponse>() {
            @Override
            public void onResponse(retrofit2.Call<StkPushResponse> call, retrofit2.Response<StkPushResponse> response) {
                btnCompleteSale.setEnabled(true);
                StkPushResponse body = response.body();

                if (response.isSuccessful() && body != null && body.getError() == null) {
                    Toast.makeText(MakeSaleActivity.this,
                            "STK push sent. Ask customer to enter M-Pesa PIN.", Toast.LENGTH_LONG).show();
                    // NOTE: this confirms the prompt was SENT, not that payment succeeded.
                    // See caveat below about confirming actual payment.
                    finalizeSale("M-Pesa");
                } else {
                    String msg = (body != null && body.getError() != null) ? body.getError() : "Payment request failed";
                    Toast.makeText(MakeSaleActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<StkPushResponse> call, Throwable t) {
                btnCompleteSale.setEnabled(true);
                Toast.makeText(MakeSaleActivity.this,
                        "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void finalizeSale(String paymentMethod) {
        Sale sale = new Sale();
        sale.setSale_grand_total(grandTotal);
        sale.setSale_payment_method(paymentMethod);
        sale.setSale_date(System.currentTimeMillis());

        long saleId = database.saleDao().insert(sale);

        for (OrderItem item : orderList) {
            Product product = item.getProduct();

            SaleItem saleItem = new SaleItem();
            saleItem.setSale_Item_sale_id((int) saleId);
            saleItem.setSale_Item_product_id(product.getProduct_id());
            saleItem.setSale_Item_quantity(item.getQuantity());
            saleItem.setSale_Item_selling_price(product.getProduct_selling_price());
            saleItem.setSale_Item_total(item.getTotalPrice());

            database.saleItemDao().insert(saleItem);

            product.setProduct_quantity(product.getProduct_quantity() - item.getQuantity());
            database.productDao().update(product);
        }

        orderList.clear();
        grandTotal = 0;

        adapter.notifyDataSetChanged();
        updateTotal();

        actProduct.setText("");
        etSaleQuantity.setText("");
        etPhoneNumber.setText("");
        selectedProduct = null;

        Toast.makeText(this, "Sale completed successfully", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(MakeSaleActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
