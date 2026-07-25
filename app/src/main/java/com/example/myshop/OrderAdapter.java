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
