package com.example.campustrade;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.VH> {

    public interface Listener {
        void onNotificationClick(Notification notification);
    }

    private Context ctx;
    private ArrayList<Notification> list;
    private Listener listener;
    private SimpleDateFormat timeFormat = new SimpleDateFormat("MMM d • h:mm a", Locale.getDefault());

    public NotificationsAdapter(Context ctx, ArrayList<Notification> list, Listener listener) {
        this.ctx = ctx;
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.notification_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Notification n = list.get(position);
        holder.title.setText(n.title);
        holder.body.setText(n.message != null ? n.message : (n.body != null ? n.body : ""));
        holder.unreadBar.setVisibility(n.read ? View.GONE : View.VISIBLE);

        // ✅ FIXED TIMESTAMP HANDLING
        long tsLong = 0L;
        try {
            if (n.timestamp != null) {
                if (n.timestamp instanceof com.google.firebase.Timestamp) {
                    tsLong = ((com.google.firebase.Timestamp) n.timestamp).toDate().getTime();
                } else if (n.timestamp instanceof Long) {
                    tsLong = (Long) n.timestamp;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        holder.time.setText(timeAgo(tsLong));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onNotificationClick(n);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class VH extends RecyclerView.ViewHolder {
        View unreadBar;
        TextView title, body, time;
        public VH(@NonNull View itemView) {
            super(itemView);
            unreadBar = itemView.findViewById(R.id.unreadBar);
            title = itemView.findViewById(R.id.tvNotifTitle);
            body = itemView.findViewById(R.id.tvNotifBody);
            time = itemView.findViewById(R.id.tvTime);
        }
    }

    private String timeAgo(long ts) {
        if (ts <= 0) return "";
        long now = System.currentTimeMillis();
        long diff = now - ts;
        long minutes = diff / 60000;
        if (minutes < 1) return "just now";
        if (minutes < 60) return minutes + "m";
        long hours = minutes / 60;
        if (hours < 24) return hours + "h";
        long days = hours / 24;
        if (days < 7) return days + "d";
        // fallback to date
        Date d = new Date(ts);
        return timeFormat.format(d);
    }
}
