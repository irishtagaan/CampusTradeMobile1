package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;

public class NotificationActivity extends AppCompatActivity implements NotificationsAdapter.Listener {

    private RecyclerView rvNotifications;
    private TextView tvEmpty, tvTitle;
    private ImageView btnHome, btnProfile;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private NotificationsAdapter adapter;
    private ArrayList<Notification> notificationList = new ArrayList<>();

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // 🔗 Connect views
        rvNotifications = findViewById(R.id.rvNotifications);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvTitle = findViewById(R.id.tvNotificationsTitle);
        btnHome = findViewById(R.id.btnHome);
        btnProfile = findViewById(R.id.btnProfile);
        swipeRefresh = findViewById(R.id.swipeRefreshNotif);

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationsAdapter(this, notificationList, this);
        rvNotifications.setAdapter(adapter);

        // 🔄 Swipe to Refresh
        swipeRefresh.setOnRefreshListener(() -> {
            listenToNotifications();
            // Stop animation after a short delay
            new android.os.Handler().postDelayed(() -> swipeRefresh.setRefreshing(false), 1500);
        });

        // ✅ Firebase setup
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in first.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupButtons();
        listenToNotifications();
    }

    private void setupButtons() {
        btnHome.setOnClickListener(v -> {
            startActivity(new Intent(NotificationActivity.this, homepage.class));
            finish();
        });

        btnProfile.setOnClickListener(v -> {
            startActivity(new Intent(NotificationActivity.this, profile.class));
            finish();
        });
    }

    // 🔥 Real-time listener for user's notifications
    private void listenToNotifications() {
        String email = currentUser.getEmail();

        if (email == null) return;

        firestore.collection("notifications")
                .whereEqualTo("recipient", email)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Toast.makeText(NotificationActivity.this, "Error loading notifications.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshots == null || snapshots.isEmpty()) {
                        tvEmpty.setVisibility(TextView.VISIBLE);
                        notificationList.clear();
                        adapter.notifyDataSetChanged();
                        return;
                    }

                    tvEmpty.setVisibility(TextView.GONE);

                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        try {
                            Notification notif = dc.getDocument().toObject(Notification.class);
                            notif.id = dc.getDocument().getId();

                            switch (dc.getType()) {
                                case ADDED:
                                    notificationList.add(0, notif);
                                    adapter.notifyItemInserted(0);
                                    break;
                                case MODIFIED:
                                    for (int i = 0; i < notificationList.size(); i++) {
                                        if (notificationList.get(i).id.equals(notif.id)) {
                                            notificationList.set(i, notif);
                                            adapter.notifyItemChanged(i);
                                            break;
                                        }
                                    }
                                    break;
                                case REMOVED:
                                    for (int i = 0; i < notificationList.size(); i++) {
                                        if (notificationList.get(i).id.equals(notif.id)) {
                                            notificationList.remove(i);
                                            adapter.notifyItemRemoved(i);
                                            break;
                                        }
                                    }
                                    break;
                            }

                        } catch (Exception ex) {
                            ex.printStackTrace();
                            Toast.makeText(NotificationActivity.this, "Invalid notification format.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    @Override
    public void onNotificationClick(Notification notification) {
        // ✅ When user taps a notification
        if (notification.id != null && !notification.read) {
            firestore.collection("notifications")
                    .document(notification.id)
                    .update("read", true);
        }

        // Handle types safely
        String type = notification.type != null ? notification.type : "";

        switch (type) {
            case "announcement":
                String displayMsg = notification.message != null ? notification.message : (notification.body != null ? notification.body : "");
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle(notification.title)
                        .setMessage(displayMsg)
                        .setPositiveButton("Close", null)
                        .show();
                break;
            case "report-update":
                String reportMsg = notification.message != null ? notification.message : (notification.body != null ? notification.body : "");
                String currentUserEmail = currentUser.getEmail();
                
                androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Report Update")
                        .setMessage(notification.title + "\n\n" + reportMsg)
                        .setPositiveButton("Close", null);

                // ✅ Action: Message Seller (only if the recipient is the reporter)
                if (currentUserEmail != null && currentUserEmail.equals(notification.reporterEmail) 
                        && notification.violatorEmail != null && !notification.violatorEmail.isEmpty()) {
                    builder.setNeutralButton("Message Seller", (dialog, which) -> {
                        Intent intent = new Intent(NotificationActivity.this, chattransactions.class);
                        intent.putExtra("sellerEmail", notification.violatorEmail);
                        intent.putExtra("sellerName", "User " + notification.violatorEmail.split("@")[0]);
                        startActivity(intent);
                    });
                }
                
                builder.show();
                break;
            case "passwordChange":
                Toast.makeText(this, "🔐 Password successfully changed!", Toast.LENGTH_SHORT).show();
                break;
            case "system":
                String sysMsg = notification.body != null ? notification.body : (notification.message != null ? notification.message : "");
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("⚙️ System Message")
                        .setMessage(sysMsg)
                        .setPositiveButton("Close", null)
                        .show();
                break;
            default:
                Toast.makeText(this, "Notification opened.", Toast.LENGTH_SHORT).show();
                break;
        }
    }
}
