```java
package com.example.myshop;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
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
```

package com.example.myshop;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {
@POST("api/stkpush")
Call<StkPushResponse> stkPush(@Body StkPushRequest request);
}

package com.example.myshop;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(
entities = {
Product.class,
Restock.class,
Sale.class,
SaleItem.class
},
version = 1,
exportSchema = false
)
public abstract class KioskDatabase extends RoomDatabase {

    public abstract ProductDao productDao();

    public abstract RestockDao restockDao();

    public abstract SaleDao saleDao();

    public abstract SaleItemDao saleItemDao();
}

package com.example.myshop;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;

// Official FastExcel Engine Imports
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class MainActivity extends AppCompatActivity {

    Button btnAddProduct, btnRestock, btnSale, btnStock, btnSales, btnExportExcel, btnExportCsv;

    private KioskDatabase database;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize KioskDB
        database = Room.databaseBuilder(
                getApplicationContext(),
                KioskDatabase.class,
                "KioskDB"
        ).allowMainThreadQueries().build();

        btnAddProduct = findViewById(R.id.btnAddProduct);
        btnRestock = findViewById(R.id.btnRestock);
        btnSale = findViewById(R.id.btnSale);
        btnStock = findViewById(R.id.btnStock);
        btnSales = findViewById(R.id.btnSales);
        btnExportExcel = findViewById(R.id.btnExportExcel);
        btnExportCsv = findViewById(R.id.btnExportCsv);

        btnAddProduct.setOnClickListener(view ->
                startActivity(new Intent(this, AddProductActivity.class)));

        btnRestock.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ViewStockActivity.class);
            startActivity(intent);
        });

        btnSale.setOnClickListener(view ->
                startActivity(new Intent(this, MakeSaleActivity.class)));

        btnStock.setOnClickListener(view ->
                startActivity(new Intent(this, ViewStockActivity.class)));

        btnSales.setOnClickListener(view ->
                startActivity(new Intent(this, ViewSalesActivity.class)));

        // File Exporter Listeners
        btnExportExcel.setOnClickListener(view -> exportDatabaseToExcel());
        btnExportCsv.setOnClickListener(view -> exportDatabaseToCsv());
    }

    // ==================== FASTEXCEL GENERATION ENGINE ====================
    private void exportDatabaseToExcel() {
        showToast("Generating Excel file, please wait...");

        executorService.execute(() -> {
            File excelFile = new File(getExternalCacheDir(), "Kiosk_Database_Export.xlsx");

            try (FileOutputStream os = new FileOutputStream(excelFile);
                 Workbook workbook = new Workbook(os, "MyShopApplication", "1.0")) {

                // 1. PRODUCTS SHEET
                Worksheet productSheet = workbook.newWorksheet("Products");
                productSheet.value(0, 0, "Product ID");
                productSheet.value(0, 1, "Name");
                productSheet.value(0, 2, "Quantity");
                productSheet.value(0, 3, "Buy Price");
                productSheet.value(0, 4, "Selling Price");
                productSheet.value(0, 5, "Created Date");

                List<Product> products = database.productDao().getAllProducts();
                int rIdx = 1;
                for (Product p : products) {
                    productSheet.value(rIdx, 0, p.getProduct_id());
                    productSheet.value(rIdx, 1, p.getProduct_name() != null ? p.getProduct_name() : "");
                    productSheet.value(rIdx, 2, p.getProduct_quantity());
                    productSheet.value(rIdx, 3, p.getProduct_buy_price());
                    productSheet.value(rIdx, 4, p.getProduct_selling_price());
                    productSheet.value(rIdx, 5, dateFormat.format(new Date(p.getProduct_created_date())));
                    rIdx++;
                }

                // 2. RESTOCKS SHEET
                Worksheet restockSheet = workbook.newWorksheet("Restocks");
                restockSheet.value(0, 0, "Restock ID");
                restockSheet.value(0, 1, "Product ID");
                restockSheet.value(0, 2, "Quantity Added");
                restockSheet.value(0, 3, "Buy Price");
                restockSheet.value(0, 4, "Selling Price");
                restockSheet.value(0, 5, "Date");

                List<Restock> restocks = database.restockDao().getAllRestocks();
                rIdx = 1;
                for (Restock r : restocks) {
                    restockSheet.value(rIdx, 0, r.getRestock_id());
                    restockSheet.value(rIdx, 1, r.getRestock_product_id());
                    restockSheet.value(rIdx, 2, r.getRestock_quantity_added());
                    restockSheet.value(rIdx, 3, r.getRestock_buy_price());
                    restockSheet.value(rIdx, 4, r.getRestock_selling_price());
                    restockSheet.value(rIdx, 5, dateFormat.format(new Date(r.getRestock_date())));
                    rIdx++;
                }

                // 3. SALES SHEET
                Worksheet saleSheet = workbook.newWorksheet("Sales");
                saleSheet.value(0, 0, "Sale ID");
                saleSheet.value(0, 1, "Grand Total");
                saleSheet.value(0, 2, "Payment Method");
                saleSheet.value(0, 3, "Date");

                List<Sale> sales = database.saleDao().getAllSales();
                rIdx = 1;
                for (Sale s : sales) {
                    saleSheet.value(rIdx, 0, s.getSale_id());
                    saleSheet.value(rIdx, 1, s.getSale_grand_total());
                    saleSheet.value(rIdx, 2, s.getSale_payment_method() != null ? s.getSale_payment_method() : "");
                    saleSheet.value(rIdx, 3, dateFormat.format(new Date(s.getSale_date())));
                    rIdx++;
                }

                // 4. SALE ITEMS SHEET
                Worksheet itemSheet = workbook.newWorksheet("Sale Items");
                itemSheet.value(0, 0, "Item ID");
                itemSheet.value(0, 1, "Sale ID");
                itemSheet.value(0, 2, "Product ID");
                itemSheet.value(0, 3, "Quantity");
                itemSheet.value(0, 4, "Selling Price");
                itemSheet.value(0, 5, "Total");

                List<SaleItem> saleItems = database.saleItemDao().getAllSaleItems();
                rIdx = 1;
                for (SaleItem si : saleItems) {
                    itemSheet.value(rIdx, 0, si.getSale_Item_id());
                    itemSheet.value(rIdx, 1, si.getSale_Item_sale_id());
                    itemSheet.value(rIdx, 2, si.getSale_Item_product_id());
                    itemSheet.value(rIdx, 3, si.getSale_Item_quantity());
                    itemSheet.value(rIdx, 4, si.getSale_Item_selling_price());
                    itemSheet.value(rIdx, 5, si.getSale_Item_total());
                    rIdx++;
                }

                showToast("Excel Export Created!");
                shareFile(excelFile, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

            } catch (IOException e) {
                e.printStackTrace();
                showToast("Excel Export failed: " + e.getMessage());
            }
        });
    }

    // ==================== FASTEXCEL EXTRACTION/IMPORT ENGINE ====================
    public void importExcelToDatabase(File excelFile) {
        if (!excelFile.exists()) {
            showToast("Import file not found!");
            return;
        }

        showToast("Restoring database from Excel...");

        executorService.execute(() -> {
            try (FileInputStream fis = new FileInputStream(excelFile);
                 ReadableWorkbook workbook = new ReadableWorkbook(fis)) {

                // FIXED: Convert Stream<Sheet> into a standard List<Sheet> using Collectors.toList()
                List<Sheet> sheets = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    sheets = workbook.getSheets().collect(Collectors.toList());
                }

                assert sheets != null;
                for (Sheet sheet : sheets) {
                    String sheetName = sheet.getName();
                    List<Row> rows = sheet.read();

                    for (Row row : rows) {
                        // Skip header labels (Row 0)
                        if (row.getRowNum() == 0) continue;

                        if (sheetName.equalsIgnoreCase("Products")) {
                            Product p = new Product();
                            p.setProduct_id((int) row.getCell(0).asNumber().doubleValue());
                            p.setProduct_name(row.getCell(1).asString());
                            p.setProduct_quantity((int) row.getCell(2).asNumber().doubleValue());


                            p.setProduct_buy_price(row.getCell(3).asNumber().doubleValue());
                            p.setProduct_selling_price(row.getCell(4).asNumber().doubleValue());
                            try {
                                p.setProduct_created_date(Objects.requireNonNull(dateFormat.parse(row.getCell(5).asString())).getTime());
                            } catch (Exception e) {
                                p.setProduct_created_date(System.currentTimeMillis());
                            }
                            database.productDao().insert(p);
                        } else if (sheetName.equalsIgnoreCase("Restocks")) {
                            Restock r = new Restock();
                            r.setRestock_id((int) row.getCell(0).asNumber().doubleValue());
                            r.setRestock_product_id((int) row.getCell(1).asNumber().doubleValue());
                            r.setRestock_quantity_added((int) row.getCell(2).asNumber().doubleValue());
                            r.setRestock_buy_price(row.getCell(3).asNumber().doubleValue());
                            r.setRestock_selling_price(row.getCell(4).asNumber().doubleValue());
                            try {
                                r.setRestock_date(Objects.requireNonNull(dateFormat.parse(row.getCell(5).asString())).getTime());
                            } catch (Exception e) {
                                r.setRestock_date(System.currentTimeMillis());
                            }
                            database.restockDao().insert(r);
                        } else if (sheetName.equalsIgnoreCase("Sales")) {
                            Sale s = new Sale();
                            s.setSale_id((int) row.getCell(0).asNumber().doubleValue());
                            s.setSale_grand_total(row.getCell(1).asNumber().doubleValue());
                            s.setSale_payment_method(row.getCell(2).asString());
                            try {
                                s.setSale_date(dateFormat.parse(row.getCell(3).asString()).getTime());
                            } catch (Exception e) {
                                s.setSale_date(System.currentTimeMillis());
                            }
                            database.saleDao().insert(s);
                        } else if (sheetName.equalsIgnoreCase("Sale Items")) {
                            SaleItem si = new SaleItem();
                            si.setSale_Item_id((int) row.getCell(0).asNumber().doubleValue());
                            si.setSale_Item_sale_id((int) row.getCell(1).asNumber().doubleValue());
                            si.setSale_Item_product_id((int) row.getCell(2).asNumber().doubleValue());
                            si.setSale_Item_quantity((int) row.getCell(3).asNumber().doubleValue());
                            si.setSale_Item_selling_price(row.getCell(4).asNumber().doubleValue());
                            si.setSale_Item_total(row.getCell(5).asNumber().doubleValue());
                            database.saleItemDao().insert(si);
                        }
                    }
                }
                showToast("Database fully restored from Excel!");
            } catch (Exception e) {
                e.printStackTrace();
                showToast("Import failed: " + e.getMessage());
            }
        });
    }
    // ==================== FLAT STACK CSV ENGINE ====================
    private void exportDatabaseToCsv() {
        showToast("Generating CSV file...");
        executorService.execute(() -> {
            File csvFile = new File(getExternalCacheDir(), "Kiosk_Database_Export.csv");
            try (FileWriter writer = new FileWriter(csvFile)) {
// 1. Products
List<Product> products = database.productDao().getAllProducts();
writer.append("=== PRODUCTS TABLE ===\n");
writer.append("Product ID,Name,Quantity,Buy Price,Selling Price,Created Date\n");
for (Product p : products) {
String cleanName = p.getProduct_name() != null ? p.getProduct_name().replace(",", " ") : "";
writer.append(String.valueOf(p.getProduct_id())).append(",")
.append(cleanName).append(",")
.append(String.valueOf(p.getProduct_quantity())).append(",")
.append(String.valueOf(p.getProduct_buy_price())).append(",")
.append(String.valueOf(p.getProduct_selling_price())).append(",")
.append(dateFormat.format(new Date(p.getProduct_created_date()))).append("\n");
}
writer.append("\n\n");
// 2. Restocks
List<Restock> restocks = database.restockDao().getAllRestocks();
writer.append("=== RESTOCKS TABLE ===\n");
writer.append("Restock ID,Product ID,Quantity Added,Buy Price,Selling Price,Date\n");
for (Restock r : restocks) {
writer.append(String.valueOf(r.getRestock_id())).append(",")
.append(String.valueOf(r.getRestock_product_id())).append(",")
.append(String.valueOf(r.getRestock_quantity_added())).append(",")
.append(String.valueOf(r.getRestock_buy_price())).append(",")
.append(String.valueOf(r.getRestock_selling_price())).append(",")
.append(dateFormat.format(new Date(r.getRestock_date()))).append("\n");
}
writer.append("\n\n");
// 3. Sales
List<Sale> sales = database.saleDao().getAllSales();
writer.append("=== SALES TABLE ===\n");
writer.append("Sale ID,Grand Total,Payment Method,Date\n");
for (Sale s : sales) {
String cleanMethod = s.getSale_payment_method() != null ? s.getSale_payment_method().replace(",", " ") : "";
writer.append(String.valueOf(s.getSale_id())).append(",")
.append(String.valueOf(s.getSale_grand_total())).append(",")
.append(cleanMethod).append(",")
.append(dateFormat.format(new Date(s.getSale_date()))).append("\n");
}
writer.append("\n\n");
// 4. Sale Items
List<SaleItem> saleItems = database.saleItemDao().getAllSaleItems();
writer.append("=== SALE ITEMS TABLE ===\n");
writer.append("Item ID,Sale ID,Product ID,Quantity,Selling Price,Total\n");
for (SaleItem si : saleItems) {
writer.append(String.valueOf(si.getSale_Item_id())).append(",")
.append(String.valueOf(si.getSale_Item_sale_id())).append(",")
.append(String.valueOf(si.getSale_Item_product_id())).append(",")
.append(String.valueOf(si.getSale_Item_quantity())).append(",")
.append(String.valueOf(si.getSale_Item_selling_price())).append(",")
.append(String.valueOf(si.getSale_Item_total())).append("\n");
}
writer.flush();
showToast("CSV Export Created!");
shareFile(csvFile, "text/comma-separated-values");
} catch (IOException e) {
e.printStackTrace();
showToast("CSV Export failed: " + e.getMessage());
}
});
}
private void shareFile(File file, String mimeType) {
Uri fileUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
Intent shareIntent = new Intent(Intent.ACTION_SEND);
shareIntent.setType(mimeType);
shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
runOnUiThread(() -> startActivity(Intent.createChooser(shareIntent, "Share Shop Report Via:")));
}
private void showToast(final String message) {
runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
}
}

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

package com.example.myshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

        public interface OnRemoveClickListener {
            void onRemove(int position);
        }

        private Context context;
        private List<OrderItem> orderList;
        private OnRemoveClickListener listener;

        public OrderAdapter(Context context,
                            List<OrderItem> orderList,
                            OnRemoveClickListener listener) {

            this.context = context;
            this.orderList = orderList;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

            View view = LayoutInflater.from(context)
                    .inflate(R.layout.item_order, parent, false);

            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

            OrderItem item = orderList.get(position);

            holder.tvOrderProduct.setText(
                    item.getProduct().getProduct_name() +
                            " ×" +
                            item.getQuantity());

            holder.tvOrderPrice.setText(
                    "Ksh " + item.getTotalPrice());

            holder.btnRemove.setOnClickListener(v -> {

                if (listener != null) {
                    listener.onRemove(position);
                }

            });

        }

        @Override
        public int getItemCount() {
            return orderList.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {

            TextView tvOrderProduct;
            TextView tvOrderPrice;
            ImageButton btnRemove;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);

                tvOrderProduct = itemView.findViewById(R.id.tvOrderProduct);
                tvOrderPrice = itemView.findViewById(R.id.tvOrderPrice);
                btnRemove = itemView.findViewById(R.id.btnRemove);
            }
        }
    }

package com.example.myshop;

public class OrderItem {

    private Product product;
    private int quantity;
    private double totalPrice;

    // Empty constructor
    public OrderItem() {
    }

    // Constructor
    public OrderItem(Product product, int quantity, double totalPrice) {
        this.product = product;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
    }

    // Getters and Setters

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }
}

package com.example.myshop;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Product")
public class Product {

    @PrimaryKey(autoGenerate = true)
    private int Product_id;

    private String Product_name;

    private int Product_quantity;

    private double Product_buy_price;

    private double Product_selling_price;

    private long Product_created_date;


    public Product() {
    }


    public int getProduct_id() {
        return Product_id;
    }

    public void setProduct_id(int product_id) {
        Product_id = product_id;
    }

    public String getProduct_name() {
        return Product_name;
    }

    public void setProduct_name(String product_name) {
        Product_name = product_name;
    }

    public int getProduct_quantity() {
        return Product_quantity;
    }

    public void setProduct_quantity(int product_quantity) {
        Product_quantity = product_quantity;
    }

    public double getProduct_buy_price() {
        return Product_buy_price;
    }

    public void setProduct_buy_price(double product_buy_price) {
        Product_buy_price = product_buy_price;
    }

    public double getProduct_selling_price() {
        return Product_selling_price;
    }

    public void setProduct_selling_price(double product_selling_price) {
        Product_selling_price = product_selling_price;
    }

    public long getProduct_created_date() {
        return Product_created_date;
    }

    public void setProduct_created_date(long product_created_date) {
        Product_created_date = product_created_date;
    }
}

package com.example.myshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {


    private Context context;
    private List<Product> productList;
    private OnProductClickListener listener;

    // Interface for item clicks
    public interface OnProductClickListener {
        void onProductClick(Product product);
    }

    // Constructor
    public ProductAdapter(Context context,
                          List<Product> productList,
                          OnProductClickListener listener) {

        this.context = context;
        this.productList = productList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_product, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Product product = productList.get(position);

        holder.tvItemProductName.setText(product.getProduct_name());
        holder.tvItemQuantity.setText("Stock : " + product.getProduct_quantity());

        // Handle item click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductClick(product);
            }
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    // Used when searching
    public void setProductList(List<Product> productList) {
        this.productList = productList;
        notifyDataSetChanged();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvItemProductName;
        TextView tvItemQuantity;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvItemProductName = itemView.findViewById(R.id.tvItemProductName);
            tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
        }
    }
}

package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ProductDao {

    @Insert
    long insert(Product product);

    @Update
    void update(Product product);

    @Query("DELETE FROM Product WHERE Product_id = :productId")
    void delete(int productId);

    @Query("SELECT * FROM Product")
    List<Product> getAllProducts();

    @Query("SELECT * FROM Product WHERE Product_id = :productId AND Product_created_date BETWEEN :startDateAndHourMilli AND :endDateAndHourMilli ORDER BY Product_created_date DESC")
    List<Product> getProductsByDateRange(int productId, long startDateAndHourMilli, long endDateAndHourMilli);


    @Query("SELECT * FROM Product WHERE Product_name LIKE '%' || :search || '%'")
    List<Product> searchProducts(String search);

    @Query("SELECT * FROM Product WHERE Product_id = :productId")
    Product getProductById(int productId);

    @Query("SELECT * FROM Product WHERE Product_name = :productName")
    Product getProductByName(String productName);

    @Query("SELECT * FROM Product WHERE Product_quantity = 0")
    List<Product> getOutOfStockProducts();

}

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

package com.example.myshop;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class Report_menu extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_menu);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}

package com.example.myshop;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
tableName = "Restock",
foreignKeys = @ForeignKey(
entity = Product.class,
parentColumns = "Product_id",
childColumns = "Restock_product_id",
onDelete = ForeignKey.CASCADE
),
indices = {@Index("Restock_product_id")}
)
public class Restock {
@PrimaryKey(autoGenerate = true)
private int Restock_id;

    private int Restock_product_id;

    private int Restock_quantity_added;

    private double Restock_buy_price;

    private double Restock_selling_price;

    private long Restock_date;

    public Restock() {
    }

    public int getRestock_id() {
        return Restock_id;
    }

    public void setRestock_id(int restock_id) {
        Restock_id = restock_id;
    }

    public int getRestock_product_id() {
        return Restock_product_id;
    }

    public void setRestock_product_id(int restock_product_id) {
        Restock_product_id = restock_product_id;
    }

    public int getRestock_quantity_added() {
        return Restock_quantity_added;
    }

    public void setRestock_quantity_added(int restock_quantity_added) {
        Restock_quantity_added = restock_quantity_added;
    }

    public double getRestock_buy_price() {
        return Restock_buy_price;
    }

    public void setRestock_buy_price(double restock_buy_price) {
        Restock_buy_price = restock_buy_price;
    }

    public double getRestock_selling_price() {
        return Restock_selling_price;
    }

    public void setRestock_selling_price(double restock_selling_price) {
        Restock_selling_price = restock_selling_price;
    }

    public long getRestock_date() {
        return Restock_date;
    }

    public void setRestock_date(long restock_date) {
        Restock_date = restock_date;
    }
}

package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface RestockDao {

    @Insert
    void insert(Restock restock);

    @Update
    void update(Restock restock);

    @Delete
    void delete(Restock restock);

    @Query("SELECT * FROM Restock")
    List<Restock> getAllRestocks();

    @Query("SELECT * FROM Restock WHERE Restock_product_id = :productId ORDER BY Restock_date DESC")
    List<Restock> getRestocksByProduct(int productId);

    @Query("SELECT * FROM Restock WHERE Restock_product_id = :productId ORDER BY Restock_date DESC LIMIT 1")
    Restock getLastRestock(int productId);
}

package com.example.myshop;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class RestockProductActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_restock_product);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}

package com.example.myshop;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Emulator -> http://10.0.2.2:3000/   |  Real device -> http://<your-pc-lan-ip>:3000/
    private static final String BASE_URL = "https://mpesa-daraja-backend-ak1u.onrender.com/";

    private static Retrofit retrofit;

    public static Retrofit getInstance() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}

package com.example.myshop;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Sale")
public class Sale {
@PrimaryKey(autoGenerate = true)
private int Sale_id;

    private double Sale_grand_total;

    private String Sale_payment_method;

    private long Sale_date;

    public Sale() {
    }

    public int getSale_id() {
        return Sale_id;
    }

    public void setSale_id(int sale_id) {
        Sale_id = sale_id;
    }

    public double getSale_grand_total() {
        return Sale_grand_total;
    }

    public void setSale_grand_total(double sale_grand_total) {
        Sale_grand_total = sale_grand_total;
    }

    public String getSale_payment_method() {
        return Sale_payment_method;
    }

    public void setSale_payment_method(String sale_payment_method) {
        Sale_payment_method = sale_payment_method;
    }

    public long getSale_date() {
        return Sale_date;
    }

    public void setSale_date(long sale_date) {
        Sale_date = sale_date;
    }
}

package com.example.myshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public class SaleAdapter extends RecyclerView.Adapter<SaleAdapter.ViewHolder> {

    public interface OnSaleClick {
        void onClick(Sale sale);
    }

    private Context context;
    private List<Sale> saleList;
    private OnSaleClick listener;

    public SaleAdapter(Context context, List<Sale> saleList, OnSaleClick listener) {
        this.context = context;
        this.saleList = saleList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_sale, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Sale sale = saleList.get(position);

        holder.tvSaleId.setText("Sale #" + sale.getSale_id());
        holder.tvSaleTotal.setText("Ksh " + sale.getSale_grand_total());

        String date = DateFormat.getDateInstance()
                .format(new Date(sale.getSale_date()));

        holder.tvSaleDate.setText(date);

        holder.itemView.setOnClickListener(v -> {
            listener.onClick(sale);
        });
    }

    @Override
    public int getItemCount() {
        return saleList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvSaleId, tvSaleTotal, tvSaleDate;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvSaleId = itemView.findViewById(R.id.tvSaleId);
            tvSaleTotal = itemView.findViewById(R.id.tvSaleTotal);
            tvSaleDate = itemView.findViewById(R.id.tvSaleDate);
        }
    }
}

package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SaleDao {

    @Insert
    long insert(Sale sale);

    @Update
    void update(Sale sale);

    @Delete
    void delete(Sale sale);

    @Query("SELECT * FROM Sale ORDER BY Sale_date DESC")
    List<Sale> getAllSales();

    @Query("SELECT * FROM Sale WHERE Sale_id = :saleId")
    Sale getSaleById(int saleId);
}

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

package com.example.myshop;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
tableName = "Sale_Item",
foreignKeys = {
@ForeignKey(
entity = Sale.class,
parentColumns = "Sale_id",
childColumns = "Sale_Item_sale_id",
onDelete = ForeignKey.CASCADE
),
@ForeignKey(
entity = Product.class,
parentColumns = "Product_id",
childColumns = "Sale_Item_product_id",
onDelete = ForeignKey.CASCADE
)
},
indices = {
@Index("Sale_Item_sale_id"),
@Index("Sale_Item_product_id")
}
)
public class SaleItem {

    @PrimaryKey(autoGenerate = true)
    private int Sale_Item_id;

    private int Sale_Item_sale_id;

    private int Sale_Item_product_id;

    private int Sale_Item_quantity;

    private double Sale_Item_selling_price;

    private double Sale_Item_total;

    public SaleItem() {
    }

    public int getSale_Item_id() {
        return Sale_Item_id;
    }

    public void setSale_Item_id(int sale_Item_id) {
        Sale_Item_id = sale_Item_id;
    }

    public int getSale_Item_sale_id() {
        return Sale_Item_sale_id;
    }

    public void setSale_Item_sale_id(int sale_Item_sale_id) {
        Sale_Item_sale_id = sale_Item_sale_id;
    }

    public int getSale_Item_product_id() {
        return Sale_Item_product_id;
    }

    public void setSale_Item_product_id(int sale_Item_product_id) {
        Sale_Item_product_id = sale_Item_product_id;
    }

    public int getSale_Item_quantity() {
        return Sale_Item_quantity;
    }

    public void setSale_Item_quantity(int sale_Item_quantity) {
        Sale_Item_quantity = sale_Item_quantity;
    }

    public double getSale_Item_selling_price() {
        return Sale_Item_selling_price;
    }

    public void setSale_Item_selling_price(double sale_Item_selling_price) {
        Sale_Item_selling_price = sale_Item_selling_price;
    }

    public double getSale_Item_total() {
        return Sale_Item_total;
    }

    public void setSale_Item_total(double sale_Item_total) {
        Sale_Item_total = sale_Item_total;
    }
}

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

package com.example.myshop;

import androidx.room.Dao;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ShopDao {
@Query("SELECT * FROM Product")
List<Product> getAllProducts();

    @Query("SELECT * FROM Restock")
    List<Restock> getAllRestocks();

    @Query("SELECT * FROM Sale")
    List<Sale> getAllSales();

    @Query("SELECT * FROM Sale_Item")
    List<SaleItem> getAllSaleItems();
}


package com.example.myshop;

public class StkPushRequest {
private String phoneNumber;
private double amount;

    public StkPushRequest(String phoneNumber, double amount) {
        this.phoneNumber = phoneNumber;
        this.amount = amount;
    }
}

package com.example.myshop;

public class StkPushResponse {
private boolean success;
private String message;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
}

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

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="@color/white"
tools:context=".AddProductActivity">

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:fillViewport="true">

        <androidx.constraintlayout.widget.ConstraintLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="16dp">

            <!-- Title (Matching Receipt Font, Size & Weight) -->
            <TextView
                android:id="@+id/tvScreenTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Add New Product"
                android:textSize="22sp"
                android:textStyle="bold"
                android:textColor="#212121"
                app:layout_constraintTop_toTopOf="parent"
                app:layout_constraintStart_toStartOf="parent"/>

            <!-- Primary Metadata Input Container Box -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardProductForm"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeWidth="1dp"
                app:strokeColor="#E0E0E0"
                app:layout_constraintTop_toBottomOf="@id/tvScreenTitle"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <!-- Field 1: Product Name Entry -->
                    <TextView
                        android:id="@+id/lblProductName"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Product Name"
                        android:textSize="14sp"
                        android:textColor="#757575"
                        android:textStyle="bold" />

                    <EditText
                        android:id="@+id/etProductName"
                        android:layout_width="match_parent"
                        android:layout_height="48dp"
                        android:layout_marginTop="4dp"
                        android:background="@android:drawable/edit_text"
                        android:hint="e.g. Premium Notebook"
                        android:inputType="textCapWords"
                        android:paddingHorizontal="10dp"
                        android:textSize="15sp"
                        android:textColorHint="@color/black"
                        android:textColor="#212121" />

                    <!-- Field 2: Initial Quantity Entry -->
                    <TextView
                        android:id="@+id/lblQuantity"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="12dp"
                        android:text="Initial Quantity"
                        android:textSize="14sp"
                        android:textColor="#757575"
                        android:textStyle="bold" />

                    <EditText
                        android:id="@+id/etQuantity"
                        android:layout_width="match_parent"
                        android:layout_height="48dp"
                        android:layout_marginTop="4dp"
                        android:background="@android:drawable/edit_text"
                        android:hint="Enter total items"
                        android:inputType="number"
                        android:textColorHint="@color/black"
                        android:paddingHorizontal="10dp"
                        android:textSize="15sp"
                        android:textColor="#212121" />




                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

            <!-- Financial Layout Block Header Label -->
            <TextView
                android:id="@+id/lblFinancials"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="24dp"
                android:text="Pricing"
                android:textStyle="bold"
                android:textSize="16sp"
                android:textColor="#212121"
                app:layout_constraintTop_toBottomOf="@id/cardProductForm"
                app:layout_constraintStart_toStartOf="parent" />

            <!-- Pricing Configuration Card Container -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardPricingForm"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="1dp"
                app:strokeWidth="1dp"
                app:strokeColor="#F5F5F5"
                app:layout_constraintTop_toBottomOf="@id/lblFinancials"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <!-- Field 3: Buying Price Entry -->
                    <TextView
                        android:id="@+id/lblBuyingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Buying Price (Ksh)"
                        android:textSize="14sp"
                        android:textColor="#757575"
                        android:textStyle="bold" />

                    <EditText
                        android:id="@+id/etBuyingPrice"
                        android:layout_width="match_parent"
                        android:layout_height="48dp"
                        android:layout_marginTop="4dp"
                        android:background="@android:drawable/edit_text"
                        android:hint="0.00"
                        android:inputType="numberDecimal"
                        android:paddingHorizontal="10dp"
                        android:textSize="15sp"
                        android:textColorHint="@color/black"
                        android:textColor="#424242" />

                    <!-- Field 4: Selling Price Entry -->
                    <TextView
                        android:id="@+id/lblSellingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="12dp"
                        android:text="Selling Price (Ksh)"
                        android:textSize="14sp"
                        android:textColor="#757575"
                        android:textStyle="bold" />

                    <EditText
                        android:id="@+id/etSellingPrice"
                        android:layout_width="match_parent"
                        android:layout_height="48dp"
                        android:layout_marginTop="4dp"
                        android:background="@android:drawable/edit_text"
                        android:hint="0.00"
                        android:textColorHint="@color/black"
                        android:inputType="numberDecimal"
                        android:paddingHorizontal="10dp"
                        android:textSize="15sp"
                        android:textColor="#424242" />

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

            <!-- Form Execution Target Button -->
            <Button
                android:id="@+id/btnSaveProduct"
                android:layout_width="0dp"
                android:layout_height="54dp"
                android:layout_marginTop="20dp"
                android:layout_marginBottom="16dp"
                android:text="Save Product"
                android:textSize="16sp"
                android:textStyle="bold"
                android:backgroundTint="#2E7D32"
                app:layout_constraintTop_toBottomOf="@id/cardPricingForm"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintBottom_toBottomOf="parent" />

        </androidx.constraintlayout.widget.ConstraintLayout>

    </ScrollView>

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="#F8F9FA"
tools:context=".MainActivity">

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:fillViewport="true">
        <androidx.constraintlayout.widget.ConstraintLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="16dp">

            <TextView
                android:id="@+id/textView2"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="My Shop"
                android:textSize="22sp"
                android:textStyle="bold"
                android:textColor="#212121"
                app:layout_constraintTop_toTopOf="parent"
                app:layout_constraintStart_toStartOf="parent" />

            <TextView
                android:id="@+id/textSubtitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="4dp"
                android:text="Manage inventory and sales operations"
                android:textColor="#757575"
                android:textSize="14sp"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintTop_toBottomOf="@+id/textView2" />


            <!-- SECTION 1: CORE ACTIONS CARD -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardCoreActions"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeWidth="1dp"
                app:strokeColor="#E0E0E0"
                app:layout_constraintTop_toBottomOf="@id/textSubtitle"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <androidx.constraintlayout.widget.ConstraintLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp">

                    <Button
                        android:id="@+id/btnSale"
                        android:layout_width="0dp"
                        android:layout_height="54dp"
                        android:text="Make Sale"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        android:backgroundTint="#2E7D32"
                        app:layout_constraintTop_toTopOf="parent"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent" />

                    <View
                        android:id="@+id/divider1"
                        android:layout_width="0dp"
                        android:layout_height="1dp"
                        android:background="#E0E0E0"
                        android:layout_marginTop="16dp"
                        app:layout_constraintTop_toBottomOf="@id/btnSale"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent" />

                    <!-- 50% Center Boundary Anchor Line -->
                    <androidx.constraintlayout.widget.Guideline
                        android:id="@+id/guidelineCore"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        app:layout_constraintGuide_percent="0.5" />

                    <Button
                        android:id="@+id/btnAddProduct"
                        android:layout_width="0dp"
                        android:layout_height="48dp"
                        android:layout_marginTop="16dp"
                        android:layout_marginEnd="6dp"
                        android:text="New Product"
                        android:textSize="14sp"
                        android:textStyle="bold"
                        android:backgroundTint="@color/white"
                        app:layout_constraintTop_toBottomOf="@id/divider1"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toStartOf="@id/guidelineCore" />

                    <Button
                        android:id="@+id/btnRestock"
                        android:layout_width="0dp"
                        android:layout_height="48dp"
                        android:layout_marginTop="16dp"
                        android:layout_marginStart="6dp"
                        android:text="Restock Item"
                        android:textSize="14sp"
                        android:textStyle="bold"
                        android:backgroundTint="@color/white"
                        app:layout_constraintTop_toBottomOf="@id/divider1"
                        app:layout_constraintStart_toEndOf="@id/guidelineCore"
                        app:layout_constraintEnd_toEndOf="parent" />

                </androidx.constraintlayout.widget.ConstraintLayout>
            </com.google.android.material.card.MaterialCardView>


            <!-- SECTION 2: VIEW DATA & REPORTS -->
            <TextView
                android:id="@+id/textSectionReports"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="24dp"
                android:text="Stock &amp; Sales"
                android:textStyle="bold"
                android:textSize="16sp"
                android:textColor="#212121"
                app:layout_constraintTop_toBottomOf="@id/cardCoreActions"
                app:layout_constraintStart_toStartOf="parent" />

            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardReports"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="1dp"
                app:strokeWidth="1dp"
                app:strokeColor="#F5F5F5"
                app:layout_constraintTop_toBottomOf="@id/textSectionReports"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <androidx.constraintlayout.widget.ConstraintLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp">

                    <androidx.constraintlayout.widget.Guideline
                        android:id="@+id/guidelineReports"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        app:layout_constraintGuide_percent="0.5" />

                    <Button
                        android:id="@+id/btnStock"
                        android:layout_width="0dp"
                        android:layout_height="48dp"
                        android:layout_marginEnd="6dp"
                        android:text="View Stock"
                        android:textColor="#212121"
                        android:textSize="14sp"
                        android:backgroundTint="#F5F5F5"
                        app:layout_constraintTop_toTopOf="parent"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toStartOf="@id/guidelineReports" />

                    <Button
                        android:id="@+id/btnSales"
                        android:layout_width="0dp"
                        android:layout_height="48dp"
                        android:layout_marginStart="6dp"
                        android:text="View Sales"
                        android:textColor="#212121"
                        android:textSize="14sp"
                        android:backgroundTint="#F5F5F5"
                        app:layout_constraintTop_toTopOf="parent"
                        app:layout_constraintStart_toEndOf="@id/guidelineReports"
                        app:layout_constraintEnd_toEndOf="parent" />

                </androidx.constraintlayout.widget.ConstraintLayout>
            </com.google.android.material.card.MaterialCardView>


            <!-- SECTION 3: UTILITIES & EXPORTS -->
            <!-- SECTION 3: UTILITIES & EXPORTS -->
            <TextView
                android:id="@+id/textSectionExport"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="24dp"
                android:text="Data Export"
                android:textStyle="bold"
                android:textSize="16sp"
                android:textColor="#212121"
                app:layout_constraintTop_toBottomOf="@id/cardReports"
                app:layout_constraintStart_toStartOf="parent" />

            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardExports"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:layout_marginBottom="16dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="1dp"
                app:strokeWidth="1dp"
                app:strokeColor="#F5F5F5"

                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintBottom_toBottomOf="parent">

            </com.google.android.material.card.MaterialCardView>

            <androidx.constraintlayout.widget.ConstraintLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:padding="16dp"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintTop_toBottomOf="@+id/textSectionExport">

                <androidx.constraintlayout.widget.Guideline
                    android:id="@+id/guidelineExports"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    app:layout_constraintGuide_percent="0.5" />

                <Button
                    android:id="@+id/btnExportExcel"
                    android:layout_width="0dp"
                    android:layout_height="48dp"
                    android:layout_marginEnd="6dp"
                    android:backgroundTint="#1F804B"
                    android:text="Export Excel"
                    android:textColor="#FFFFFF"
                    android:textSize="14sp"
                    android:textStyle="bold"
                    app:layout_constraintEnd_toStartOf="@id/guidelineExports"
                    app:layout_constraintStart_toStartOf="parent"
                    app:layout_constraintTop_toTopOf="parent" />

                <Button
                    android:id="@+id/btnExportCsv"
                    android:layout_width="0dp"
                    android:layout_height="48dp"
                    android:layout_marginStart="6dp"
                    android:backgroundTint="#757575"
                    android:text="Export CSV"
                    android:textColor="#FFFFFF"
                    android:textSize="14sp"
                    android:textStyle="bold"
                    app:layout_constraintEnd_toEndOf="parent"
                    app:layout_constraintStart_toEndOf="@id/guidelineExports"
                    app:layout_constraintTop_toTopOf="parent" />

            </androidx.constraintlayout.widget.ConstraintLayout>

        </androidx.constraintlayout.widget.ConstraintLayout>
    </ScrollView>
</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="#F8F9FA"
tools:context=".MakeSaleActivity">

    <!-- Top Input Card Context Area -->
    <com.google.android.material.card.MaterialCardView
        android:id="@+id/cardInputs"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        app:cardCornerRadius="16dp"
        app:cardElevation="3dp"
        app:strokeWidth="0dp"
        app:layout_constraintTop_toTopOf="parent">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="16dp">

            <!-- Product Dropdown Section -->
            <com.google.android.material.textfield.TextInputLayout
                style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox.ExposedDropdownMenu"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:hint="Search Product"
                app:startIconDrawable="@android:drawable/ic_menu_search">

                <AutoCompleteTextView
                    android:id="@+id/actProduct"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp"
                    android:textSize="15sp" />
            </com.google.android.material.textfield.TextInputLayout>

            <!-- Quantity Input Section -->
            <com.google.android.material.textfield.TextInputLayout
                style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                android:hint="Quantity"
                app:startIconDrawable="@android:drawable/ic_input_add">

                <EditText
                    android:id="@+id/etSaleQuantity"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:inputType="number"
                    android:textSize="15sp" />
            </com.google.android.material.textfield.TextInputLayout>

            <!-- Payment Methods Radio Container -->
            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                android:text="Payment Method"
                android:textColor="#616161"
                android:textSize="13sp"
                android:textStyle="bold" />

            <RadioGroup
                android:id="@+id/rgPayment"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:orientation="horizontal">

                <RadioButton
                    android:id="@+id/rbCash"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:checked="true"
                    android:text="Cash"
                    android:textSize="15sp" />

                <RadioButton
                    android:id="@+id/rbMpesa"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="M-Pesa"
                    android:textSize="15sp" />
            </RadioGroup>

            <!-- Add Item Button View Component -->
            <com.google.android.material.button.MaterialButton
                android:id="@+id/btnAddItem"
                android:layout_width="match_parent"
                android:layout_height="54dp"
                android:layout_marginTop="16dp"
                android:text="Add Item to Order"
                android:textSize="15sp"
                android:textStyle="bold"
                app:cornerRadius="12dp"
                app:icon="@android:drawable/ic_input_add" />

        </LinearLayout>
    </com.google.android.material.card.MaterialCardView>

    <!-- Cart Layout Header Label -->
    <TextView
        android:id="@+id/txtOrder"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="20dp"
        android:layout_marginTop="16dp"
        android:text="Current Orders"
        android:textColor="#212121"
        android:textSize="16sp"
        android:textStyle="bold"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/cardInputs" />

    <!-- Current Order Items List Framework -->
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rvOrder"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginHorizontal="8dp"
        android:layout_marginTop="8dp"
        android:layout_marginBottom="12dp"
        app:layout_constraintBottom_toTopOf="@+id/cardCheckoutPanel"
        app:layout_constraintTop_toBottomOf="@id/txtOrder" />

    <!-- Bottom Distinct Sticky Checkout Container Summary Panel -->
    <com.google.android.material.card.MaterialCardView
        android:id="@+id/cardCheckoutPanel"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:cardCornerRadius="24dp"
        app:cardElevation="12dp"
        app:strokeWidth="0dp"
        app:layout_constraintBottom_toBottomOf="parent">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:background="#FFFFFF"
            android:orientation="vertical"
            android:padding="20dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="horizontal">

                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="Grand Total Amount:"
                    android:textColor="#616161"
                    android:textSize="15sp" />

                <TextView
                    android:id="@+id/tvGrandTotal"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Ksh 0.00"
                    android:textColor="#1B5E20"
                    android:textSize="22sp"
                    android:textStyle="bold" />
            </LinearLayout>

            <com.google.android.material.button.MaterialButton
                android:id="@+id/btnCompleteSale"
                android:layout_width="match_parent"
                android:layout_height="56dp"
                android:layout_marginTop="16dp"
                android:backgroundTint="#2E7D32"
                android:text="Complete Order Sale"
                android:textSize="16sp"
                android:textStyle="bold"
                app:cornerRadius="14dp" />

        </LinearLayout>
    </com.google.android.material.card.MaterialCardView>

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="#F8F9FA"
tools:context=".ProductDetailsActivity">

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent">
        <androidx.constraintlayout.widget.ConstraintLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="16dp">

            <!-- 1. HERO HEADER AREA -->
            <TextView
                android:id="@+id/tvProductName"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:text="Product Name"
                android:textColor="#212121"
                android:textSize="26sp"
                android:textStyle="bold"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintTop_toTopOf="parent" />

            <!-- 2. STATUS CARD (CONVERTED CONTENT TO FLAT CONSTRAINTLAYOUT) -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardStockStatus"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                app:cardCornerRadius="16dp"
                app:cardElevation="2dp"
                app:strokeWidth="0dp"
                app:layout_constraintTop_toBottomOf="@id/tvProductName"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <androidx.constraintlayout.widget.ConstraintLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp">

                    <!-- Row 1: Stock Status (Spans Left Side) -->
                    <TextView
                        android:id="@+id/txtQuantity"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Current Stock"
                        android:textColor="#757575"
                        android:textSize="12sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toTopOf="parent" />

                    <TextView
                        android:id="@+id/tvQuantity"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="20"
                        android:textColor="#1B5E20"
                        android:textSize="20sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toBottomOf="@id/txtQuantity" />

                    <!-- Row 2: Buying Price (Left Side) -->
                    <TextView
                        android:id="@+id/txtBuyingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:text="Buying Price"
                        android:textColor="#757575"
                        android:textSize="12sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toBottomOf="@id/tvQuantity" />

                    <TextView
                        android:id="@+id/tvBuyingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Ksh 55"
                        android:textColor="#212121"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toBottomOf="@id/txtBuyingPrice" />

                    <!-- Row 2: Selling Price (Right Side) -->
                    <TextView
                        android:id="@+id/txtSellingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Selling Price"
                        android:textColor="#757575"
                        android:textSize="12sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="@id/guidelineVertical"
                        app:layout_constraintTop_toTopOf="@id/txtBuyingPrice" />

                    <TextView
                        android:id="@+id/tvSellingPrice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Ksh 65"
                        android:textColor="#2E7D32"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="@id/guidelineVertical"
                        app:layout_constraintTop_toBottomOf="@id/txtSellingPrice" />

                    <!-- Row 3: Date Added (Left Side) -->
                    <TextView
                        android:id="@+id/txtDateAdded"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:text="Date Added"
                        android:textColor="#757575"
                        android:textSize="12sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toBottomOf="@id/tvBuyingPrice" />

                    <TextView
                        android:id="@+id/tvDateAdded"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="04 Jul 2026"
                        android:textColor="#212121"
                        android:textSize="14sp"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintTop_toBottomOf="@id/txtDateAdded"
                        app:layout_constraintBottom_toBottomOf="parent" />

                    <!-- Row 3: Last Restock (Right Side) -->
                    <TextView
                        android:id="@+id/txtLastRestock"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Last Restock"
                        android:textColor="#757575"
                        android:textSize="12sp"
                        android:textStyle="bold"
                        app:layout_constraintStart_toStartOf="@id/guidelineVertical"
                        app:layout_constraintTop_toTopOf="@id/txtDateAdded" />

                    <TextView
                        android:id="@+id/tvLastRestock"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="05 Jul 2026"
                        android:textColor="#212121"
                        android:textSize="14sp"
                        app:layout_constraintStart_toStartOf="@id/guidelineVertical"
                        app:layout_constraintTop_toBottomOf="@id/txtLastRestock"
                        app:layout_constraintBottom_toBottomOf="parent" />

                    <!-- Vertical Center Guideline for Balanced 2-Column Split -->
                    <androidx.constraintlayout.widget.Guideline
                        android:id="@+id/guidelineVertical"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        app:layout_constraintGuide_percent="0.5" />

                </androidx.constraintlayout.widget.ConstraintLayout>
            </com.google.android.material.card.MaterialCardView>

            <!-- 3. INPUT FORM ACTION HEADER -->
            <TextView
                android:id="@+id/lblRestockForm"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="24dp"
                android:layout_marginStart="4dp"
                android:text="Restock"
                android:textStyle="bold"
                android:textSize="16sp"
                android:textColor="#212121"
                app:layout_constraintTop_toBottomOf="@id/cardStockStatus"
                app:layout_constraintStart_toStartOf="parent"/>

            <!-- INPUT FORM CARD (CONVERTED CONTENT TO FLAT CONSTRAINTLAYOUT) -->
            <com.google.android.material.card.MaterialCardView


                android:id="@+id/cardForm"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                app:cardCornerRadius="16dp"
                app:cardElevation="2dp"
                app:strokeWidth="0dp"
                app:layout_constraintTop_toBottomOf="@id/lblRestockForm"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">
                <androidx.constraintlayout.widget.ConstraintLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp">
                    <com.google.android.material.textfield.TextInputLayout
                        android:id="@+id/tilQuantity"
                        style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Quantity to Add"
                        app:startIconDrawable="@android:drawable/ic_input_add"
                        app:layout_constraintTop_toTopOf="parent"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent">
                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/etRestockQuantity"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="number" />
                    </com.google.android.material.textfield.TextInputLayout>
                    <com.google.android.material.textfield.TextInputLayout
                        android:id="@+id/tilBuyingPrice"
                        style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:hint="New Buying Price (Ksh)"
                        app:startIconDrawable="@android:drawable/ic_menu_edit"
                        app:layout_constraintTop_toBottomOf="@id/tilQuantity"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent">
                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/etRestockBuyingPrice"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="numberDecimal" />
                    </com.google.android.material.textfield.TextInputLayout>
                    <com.google.android.material.textfield.TextInputLayout
                        android:id="@+id/tilSellingPrice"
                        style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:hint="New Selling Price (Ksh)"
                        app:startIconDrawable="@android:drawable/ic_menu_edit"
                        app:layout_constraintTop_toBottomOf="@id/tilBuyingPrice"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent">
                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/etRestockSellingPrice"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="numberDecimal" />
                    </com.google.android.material.textfield.TextInputLayout>
                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnRestock"
                        android:layout_width="match_parent"
                        android:layout_height="54dp"
                        android:layout_marginTop="20dp"
                        android:text="Execute Restock"
                        android:textSize="15sp"
                        android:textStyle="bold"
                        app:cornerRadius="12dp"
                        app:layout_constraintTop_toBottomOf="@id/tilSellingPrice"
                        app:layout_constraintStart_toStartOf="parent"
                        app:layout_constraintEnd_toEndOf="parent"
                        app:layout_constraintBottom_toBottomOf="parent" />
                </androidx.constraintlayout.widget.ConstraintLayout>
            </com.google.android.material.card.MaterialCardView>
            <com.google.android.material.button.MaterialButton
                android:id="@+id/btnDelete"
                style="@style/Widget.MaterialComponents.Button.OutlinedButton"
                android:layout_width="match_parent"
                android:layout_height="54dp"
                android:layout_marginTop="24dp"
                android:text="Delete Product From Kiosk"
                android:textColor="#D32F2F"
                android:textSize="15sp"
                android:textStyle="bold"
                app:strokeColor="#D32F2F"
                app:cornerRadius="12dp"
                app:layout_constraintTop_toBottomOf="@id/cardForm"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintBottom_toBottomOf="parent"
                android:layout_marginBottom="16dp"/>
        </androidx.constraintlayout.widget.ConstraintLayout>
    </ScrollView>



</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
tools:context=".Report_menu">

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
tools:context=".RestockProductActivity">

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="@color/white"
tools:context=".SaleDetailsActivity">

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <androidx.constraintlayout.widget.ConstraintLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="16dp">

            <!-- Title -->
            <TextView
                android:id="@+id/tvSaleTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Sale Receipt Info"
                android:textSize="22sp"
                android:textStyle="bold"
                android:textColor="#212121"
                app:layout_constraintTop_toTopOf="parent"
                app:layout_constraintStart_toStartOf="parent"/>

            <!-- Metadata Info Card Box -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/cardMetaData"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeWidth="1dp"
                app:strokeColor="#E0E0E0"
                app:layout_constraintTop_toBottomOf="@id/tvSaleTitle"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:id="@+id/tvSaleReceiptId"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Receipt ID: Loading..."
                        android:textSize="14sp"
                        android:textColor="#757575" />

                    <TextView
                        android:id="@+id/tvSaleDate"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="4dp"
                        android:text="Date: Loading..."
                        android:textSize="14sp"
                        android:textColor="#757575" />

                    <TextView
                        android:id="@+id/tvSalePaymentMethod"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="4dp"
                        android:text="Payment: Loading..."
                        android:textSize="14sp"
                        android:textColor="#757575" />

                    <!-- FIXED: Removed the invalid getLayoutDirection attribute line -->
                    <View
                        android:layout_width="match_parent"
                        android:layout_height="1dp"
                        android:background="#E0E0E0"
                        android:layout_marginVertical="12dp" />

                    <TextView
                        android:id="@+id/tvSaleTotal"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="Total Amount: Ksh 0.00"
                        android:textSize="20sp"
                        android:textStyle="bold"
                        android:textColor="#2E7D32" />

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>


            <!-- Line Items Header Label -->
            <TextView
                android:id="@+id/lblItems"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="24dp"
                android:text="Items Summary"
                android:textStyle="bold"
                android:textSize="16sp"
                android:textColor="#212121"
                app:layout_constraintTop_toBottomOf="@id/cardMetaData"
                app:layout_constraintStart_toStartOf="parent" />

            <!-- Items Content Container Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="1dp"
                app:strokeWidth="1dp"
                app:strokeColor="#F5F5F5"
                app:layout_constraintTop_toBottomOf="@id/lblItems"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintBottom_toBottomOf="parent"
                android:layout_marginBottom="16dp">

                <TextView
                    android:id="@+id/tvSaleItems"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:padding="16dp"
                    android:text="No data"
                    android:lineSpacingExtra="8dp"
                    android:textSize="15sp"
                    android:textColor="@color/white" />

            </com.google.android.material.card.MaterialCardView>

        </androidx.constraintlayout.widget.ConstraintLayout>

    </ScrollView>

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
tools:context=".ViewSalesActivity"
android:background="@color/white"
android:padding="12dp">

    <ImageButton
        android:id="@+id/btnBack"
        android:layout_width="40dp"
        android:layout_height="40dp"
        android:background="?android:attr/actionBarItemBackground"
        android:contentDescription="Go Back"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:srcCompat="@drawable/baseline_arrow_back_24" />

    <TextView
        android:id="@+id/txtTitle"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Sales History"
        android:textSize="20sp"
        android:textColor="@color/black"
        android:textStyle="bold"
        app:layout_constraintBottom_toBottomOf="@+id/btnBack"
        app:layout_constraintStart_toEndOf="@+id/btnBack"
        app:layout_constraintTop_toTopOf="parent" />

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rvSales"
        android:layout_width="384dp"
        android:layout_height="659dp"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@+id/btnBack" />

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:id="@+id/main"
android:layout_width="match_parent"
android:layout_height="match_parent"
android:background="#F8F9FA"
tools:context=".ViewStockActivity">

    <!-- Top Screen Header Title -->
    <TextView
        android:id="@+id/textView"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="16dp"
        android:layout_marginTop="16dp"
        android:text="Inventory Stock"
        android:textSize="22sp"
        android:textStyle="bold"
        android:textColor="#212121"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent" />

    <!-- Modern Search Field Container with Start Icon and Clear Button -->
    <com.google.android.material.textfield.TextInputLayout
        android:id="@+id/tilSearch"
        style="@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginHorizontal="16dp"
        android:layout_marginTop="12dp"
        app:hintTextColor="@color/black"
        android:hint="Search product name..."
        app:startIconDrawable="@android:drawable/ic_menu_search"
        app:endIconMode="clear_text"
        app:boxCornerRadiusTopStart="12dp"
        app:boxCornerRadiusTopEnd="12dp"
        app:boxCornerRadiusBottomStart="12dp"
        app:boxCornerRadiusBottomEnd="12dp"
        app:layout_constraintTop_toBottomOf="@id/textView"
        app:layout_constraintStart_toStartOf="parent"
        app:boxStrokeColor="@color/black"
        app:layout_constraintEnd_toEndOf="parent">

        <com.google.android.material.textfield.TextInputEditText
            android:id="@+id/etSearchProduct"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:inputType="text"

            android:textSize="15sp"
            android:textColor="#212121"/>
    </com.google.android.material.textfield.TextInputLayout>

    <!-- Stock Records List Layout (FIXED: Constrained to Parent Bottom edge) -->
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rvProducts"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="12dp"
        android:clipToPadding="false"
        android:padding="8dp"
        android:paddingBottom="16dp"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintHorizontal_bias="1.0"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/tilSearch"
        app:layout_constraintVertical_bias="0.0" />

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>

<androidx.constraintlayout.widget.ConstraintLayout
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
android:layout_width="match_parent"
android:layout_height="wrap_content"
android:padding="12dp">

    <TextView
        android:id="@+id/tvOrderProduct"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:text="Milk ×2"
        android:textSize="16sp"
        android:textStyle="bold"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintEnd_toStartOf="@id/tvOrderPrice"/>

    <TextView
        android:id="@+id/tvOrderPrice"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Ksh 130"
        android:textStyle="bold"
        android:textColor="@color/black"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintEnd_toStartOf="@id/btnRemove"
        android:layout_marginEnd="12dp"/>

    <ImageButton
        android:id="@+id/btnRemove"
        android:layout_width="40dp"
        android:layout_height="40dp"
        android:background="?attr/selectableItemBackgroundBorderless"
        android:src="@android:drawable/ic_delete"
        android:contentDescription="Remove Item"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintEnd_toEndOf="parent"/>

</androidx.constraintlayout.widget.ConstraintLayout>

<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
xmlns:tools="http://schemas.android.com/tools"
android:layout_width="match_parent"
android:layout_height="wrap_content"
android:layout_marginHorizontal="12dp"
android:layout_marginVertical="6dp"
app:cardBackgroundColor="?android:attr/colorBackground"
app:cardCornerRadius="12dp"
app:cardElevation="2dp">

    <androidx.constraintlayout.widget.ConstraintLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:padding="16dp">

        <!-- Left Side: Product Name (Anti-collision width configuration) -->
        <TextView
            android:id="@+id/tvItemProductName"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginEnd="16dp"
            android:text="Product Name"
            android:textColor="?android:attr/textColorPrimary"
            android:textSize="18sp"
            android:textStyle="bold"
            android:ellipsize="end"
            android:singleLine="true"
            app:layout_constraintEnd_toStartOf="@id/tvItemQuantity"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

        <!-- Right Side: Stock Counter (Aligned to center vertically) -->
        <TextView
            android:id="@+id/tvItemQuantity"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Stock: 0"
            android:textColor="?android:attr/textColorSecondary"
            android:textSize="14sp"
            android:textStyle="bold"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

    </androidx.constraintlayout.widget.ConstraintLayout>
</androidx.cardview.widget.CardView>

<?xml version="1.0" encoding="utf-8"?>
<com.google.android.material.card.MaterialCardView
xmlns:android="http://schemas.android.com/apk/res/android"
xmlns:app="http://schemas.android.com/apk/res-auto"
android:layout_width="match_parent"
android:layout_height="wrap_content"
android:layout_marginHorizontal="12dp"
android:layout_marginVertical="6dp"
app:cardCornerRadius="12dp"
app:cardElevation="2dp"
app:strokeWidth="1dp"
app:strokeColor="#E0E0E0">

    <androidx.constraintlayout.widget.ConstraintLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:padding="16dp">

        <!-- Left Side: Sale ID -->
        <TextView
            android:id="@+id/tvSaleId"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Sale #1"
            android:textColor="@color/white"
            android:textSize="16sp"
            android:textStyle="bold"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

        <!-- Left Side: Sale Date (Positioned cleanly below Sale ID) -->
        <TextView
            android:id="@+id/tvSaleDate"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="4dp"
            android:text="04 Jul 2026"
            android:textColor="#757575"
            android:textSize="13sp"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/tvSaleId" />

        <!-- Right Side: Sale Grand Total (Large, distinct green font) -->
        <TextView
            android:id="@+id/tvSaleTotal"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Ksh 240"
            android:textColor="#2E7D32"
            android:textSize="18sp"
            android:textStyle="bold"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

    </androidx.constraintlayout.widget.ConstraintLayout>

</com.google.android.material.card.MaterialCardView>