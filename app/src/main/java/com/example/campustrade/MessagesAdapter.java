package com.example.campustrade;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class MessagesAdapter extends RecyclerView.Adapter<MessagesAdapter.ViewHolder> {

    private final List<UserChat> chatList;
    private final OnUserClickListener listener;

    public interface OnUserClickListener {
        void onUserClick(UserChat user);
    }

    public MessagesAdapter(List<UserChat> chatList, OnUserClickListener listener) {
        this.chatList = chatList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserChat user = chatList.get(position);

        // ✅ Show user name
        holder.name.setText(user.getName() != null ? user.getName() : "Unknown User");

        // ✅ Show last message or fallback
        if (user.getLastMessage() != null && !user.getLastMessage().isEmpty()) {
            holder.lastMessage.setText(user.getLastMessage());
        } else {
            holder.lastMessage.setText("No messages yet");
        }

        // ✅ Load profile image (fixed getter)
        if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(user.getProfileImageUrl())
                    .placeholder(R.drawable.profile) // default placeholder
                    .into(holder.avatar);
        } else {
            holder.avatar.setImageResource(R.drawable.profile);
        }

        // ✅ Handle user click
        holder.itemView.setOnClickListener(v -> listener.onUserClick(user));
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView name, lastMessage;

        ViewHolder(View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.ivUserAvatar);
            name = itemView.findViewById(R.id.tvUserName);
            lastMessage = itemView.findViewById(R.id.tvLastMessage);
        }
    }
}
