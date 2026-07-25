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
