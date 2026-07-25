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
