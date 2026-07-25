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


