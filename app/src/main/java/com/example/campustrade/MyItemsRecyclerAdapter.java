package com.example.campustrade;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.util.ArrayList;

public class MyItemsRecyclerAdapter extends RecyclerView.Adapter<MyItemsRecyclerAdapter.ViewHolder> {

    private Context context;
    private ArrayList<item> itemList;

    public interface OnItemClickListener {
        void onItemClick(item selectedItem);
    }

    public interface OnMarkSoldListener {
        void onMarkSold(item selectedItem, int position);
    }

    private OnItemClickListener listener;
    private OnMarkSoldListener markSoldListener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setOnMarkSoldListener(OnMarkSoldListener listener) {
        this.markSoldListener = listener;
    }

    public MyItemsRecyclerAdapter(Context context, ArrayList<item> itemList) {
        this.context = context;
        this.itemList = itemList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_my_post, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        item currentItem = itemList.get(position);

        holder.tvItemName.setText(currentItem.getName());
        holder.tvItemPrice.setText(currentItem.getPrice());

        if (currentItem.isSold()) {
            holder.tvItemStatus.setText("SOLD");
            holder.tvItemStatus.setTextColor(0xFFFF4444);
            holder.btnMarkSold.setVisibility(View.GONE);
        } else {
            holder.tvItemStatus.setText("AVAILABLE");
            holder.tvItemStatus.setTextColor(0xFF4CAF50);
            holder.btnMarkSold.setVisibility(View.VISIBLE);
        }

        // Load image using Glide
        if (currentItem.getImageUrl() != null && !currentItem.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(currentItem.getImageUrl())
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.imageplaceholder)
                    .error(R.drawable.imageplaceholder)
                    .into(holder.imgItem);
        } else {
            holder.imgItem.setImageResource(R.drawable.imageplaceholder);
        }

        // Handle item click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(currentItem);
            }
        });

        // Handle Mark as Sold
        holder.btnMarkSold.setOnClickListener(v -> {
            if (markSoldListener != null) {
                markSoldListener.onMarkSold(currentItem, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgItem;
        TextView tvItemName, tvItemPrice, tvItemStatus;
        Button btnMarkSold;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgItem = itemView.findViewById(R.id.imgItem);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            tvItemStatus = itemView.findViewById(R.id.tvItemStatus);
            btnMarkSold = itemView.findViewById(R.id.btnMarkSold);
        }
    }
}
