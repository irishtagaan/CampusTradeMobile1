package com.example.campustrade;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campustrade.ai.ImageCategoryClassifier;

import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private final List<PostModel> postList;
    private final OnItemClickListener listener;

    // ✅ Create an interface for item clicks
    public interface OnItemClickListener {
        void onItemClick(PostModel post);
    }

    // ✅ Updated constructor
    public PostAdapter(List<PostModel> postList, OnItemClickListener listener) {
        this.postList = postList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        PostModel post = postList.get(position);

        holder.itemName.setText(post.getItemName());
        holder.itemPrice.setText("₱" + post.getItemPrice());
        holder.itemDescription.setText(post.getItemDescription());

        // 🏷️ Show category badge if available
        String category = post.getCategory();
        if (category != null && !category.isEmpty()) {
            String emoji = ImageCategoryClassifier.getCategoryEmoji(category);
            holder.tvCategory.setText(emoji + " " + category);
            holder.tvCategory.setVisibility(View.VISIBLE);
        } else {
            holder.tvCategory.setVisibility(View.GONE);
        }

        // ✅ Load image safely
        Glide.with(holder.itemView.getContext())
                .load(post.getImageUrl())
                .placeholder(R.drawable.imageplaceholder)
                .into(holder.itemImage);

        // ✅ Set item click listener
        holder.itemView.setOnClickListener(v -> listener.onItemClick(post));
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    // ✅ ViewHolder class
    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView itemName, itemPrice, itemDescription, tvCategory;
        ImageView itemImage;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            itemName = itemView.findViewById(R.id.itemName);
            itemPrice = itemView.findViewById(R.id.itemPrice);
            itemDescription = itemView.findViewById(R.id.itemDescription);
            itemImage = itemView.findViewById(R.id.itemImage);
            tvCategory = itemView.findViewById(R.id.tvCategory);
        }
    }
}
