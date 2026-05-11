package com.example.campustrade;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campustrade.ai.ImageCategoryClassifier;
import com.example.campustrade.ai.SemanticSearchEngine;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class homepage extends AppCompatActivity {

    private RecyclerView recyclerPosts;
    private FloatingActionButton addpostbtn;
    private ImageView bprofile, messageIcon, notificationBell;
    private EditText searchInput;
    private TextView tvNoResults;
    private LinearLayout chipContainer;
    private ProgressBar progressSearch;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;

    private FirebaseFirestore db;
    private ArrayList<PostModel> postList;
    private ArrayList<PostModel> filteredList;
    private PostAdapter adapter;
    private ListenerRegistration postListener;

    // 🔔 Notification listener
    private ListenerRegistration notificationListener;
    private int unseenNotifications = 0;

    // 🧠 AI Search
    private SemanticSearchEngine searchEngine;
    private Handler searchHandler;
    private String activeCategory = "All"; // Currently selected filter

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.homeactivity);

        recyclerPosts = findViewById(R.id.recyclerPosts);
        addpostbtn = findViewById(R.id.addpostbtn);
        bprofile = findViewById(R.id.profileIcon);
        messageIcon = findViewById(R.id.messageIcon);
        notificationBell = findViewById(R.id.notificationBell);
        searchInput = findViewById(R.id.searchInput);
        tvNoResults = findViewById(R.id.tvNoResults);
        chipContainer = findViewById(R.id.chipContainer);
        progressSearch = findViewById(R.id.progressSearch);
        swipeRefresh = findViewById(R.id.swipeRefresh);

        recyclerPosts.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        postList = new ArrayList<>();
        filteredList = new ArrayList<>();

        adapter = new PostAdapter(filteredList, this::onItemClick);
        recyclerPosts.setAdapter(adapter);

        // 🧠 AI Search Engine
        searchEngine = new SemanticSearchEngine(this);
        searchHandler = new Handler(Looper.getMainLooper());

        // Build category filter chips
        buildCategoryChips();

        // Load posts live
        loadPostsRealtime();

        // 🔔 Listen to notifications in real-time
        listenToNotifications();

        // 🔄 Swipe to Refresh
        swipeRefresh.setOnRefreshListener(() -> {
            loadPostsRealtime();
            listenToNotifications();
            
            // Stop animation after a short delay
            new Handler().postDelayed(() -> swipeRefresh.setRefreshing(false), 1500);
        });

        // Button actions
        addpostbtn.setOnClickListener(v ->
                startActivity(new Intent(this, addpost.class)));
        bprofile.setOnClickListener(v ->
                startActivity(new Intent(this, profile.class)));
        messageIcon.setOnClickListener(v ->
                startActivity(new Intent(this, messages.class)));
        notificationBell.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationActivity.class)));

        // 🧠 AI-powered search with debounce
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                    int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s,
                    int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();
                searchHandler.removeCallbacksAndMessages(null);

                if (query.isEmpty()) {
                    // Reset to category filter
                    applyCategoryFilter();
                    return;
                }

                if (query.length() < 3) {
                    // Too short for AI, use basic filter
                    filterBasic(query);
                    return;
                }

                // Debounce 800ms then trigger AI search
                searchHandler.postDelayed(() -> {
                    performAISearch(query);
                }, 800);
            }
        });
    }

    // ═══════════════════════════════════════════════════════
    // 🏷️ Category Filter Chips
    // ═══════════════════════════════════════════════════════

    private void buildCategoryChips() {
        chipContainer.removeAllViews();

        // "All" chip first
        String[] allCategories = new String[
                ImageCategoryClassifier.CATEGORIES.length + 1];
        allCategories[0] = "All";
        System.arraycopy(ImageCategoryClassifier.CATEGORIES, 0,
                allCategories, 1,
                ImageCategoryClassifier.CATEGORIES.length);

        for (String cat : allCategories) {
            TextView chip = createChip(cat);
            chipContainer.addView(chip);
        }

        // Highlight "All" by default
        updateChipSelection("All");
    }

    private TextView createChip(String category) {
        TextView chip = new TextView(this);

        String emoji = category.equals("All") ? "🏠" :
                ImageCategoryClassifier.getCategoryEmoji(category);
        chip.setText(emoji + " " + category);
        chip.setTextSize(12);
        chip.setPadding(24, 10, 24, 10);
        chip.setTextColor(Color.parseColor("#555555"));

        // Rounded background
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(50f);
        bg.setColor(Color.WHITE);
        bg.setStroke(2, Color.parseColor("#DDDDDD"));
        chip.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 10, 0);
        chip.setLayoutParams(params);
        chip.setGravity(Gravity.CENTER);

        chip.setOnClickListener(v -> {
            activeCategory = category;
            updateChipSelection(category);
            applyCategoryFilter();
            searchInput.setText(""); // Clear search
        });

        chip.setTag(category);
        return chip;
    }

    private void updateChipSelection(String selected) {
        for (int i = 0; i < chipContainer.getChildCount(); i++) {
            TextView chip = (TextView) chipContainer.getChildAt(i);
            String tag = (String) chip.getTag();
            boolean isSelected = tag.equals(selected);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(50f);

            if (isSelected) {
                bg.setColor(Color.parseColor("#42A5F5"));
                bg.setStroke(0, Color.TRANSPARENT);
                chip.setTextColor(Color.WHITE);
                chip.setTypeface(null, Typeface.BOLD);
            } else {
                bg.setColor(Color.WHITE);
                bg.setStroke(2, Color.parseColor("#DDDDDD"));
                chip.setTextColor(Color.parseColor("#555555"));
                chip.setTypeface(null, Typeface.NORMAL);
            }

            chip.setBackground(bg);
        }
    }

    private void applyCategoryFilter() {
        filteredList.clear();

        if (activeCategory.equals("All")) {
            filteredList.addAll(postList);
        } else {
            for (PostModel post : postList) {
                if (activeCategory.equalsIgnoreCase(post.getCategory())) {
                    filteredList.add(post);
                }
            }
        }

        adapter.notifyDataSetChanged();
        tvNoResults.setVisibility(
                filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ═══════════════════════════════════════════════════════
    // 🧠 AI Feature 3: Semantic Search
    // ═══════════════════════════════════════════════════════

    private void performAISearch(String query) {
        progressSearch.setVisibility(View.VISIBLE);

        // Use items from active category filter as search pool
        List<PostModel> searchPool = activeCategory.equals("All")
                ? postList : filteredList;

        searchEngine.search(query, searchPool,
                new SemanticSearchEngine.SearchCallback() {
            @Override
            public void onResults(List<PostModel> ranked) {
                runOnUiThread(() -> {
                    progressSearch.setVisibility(View.GONE);
                    filteredList.clear();
                    filteredList.addAll(ranked);
                    adapter.notifyDataSetChanged();

                    tvNoResults.setVisibility(
                            ranked.isEmpty() ? View.VISIBLE : View.GONE);

                    if (!ranked.isEmpty()) {
                        recyclerPosts.scrollToPosition(0);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressSearch.setVisibility(View.GONE);
                    // Fallback to basic search
                    filterBasic(query);
                    Toast.makeText(homepage.this,
                            "AI search unavailable, using basic search",
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * Basic fallback search (original Levenshtein approach).
     */
    private void filterBasic(String query) {
        filteredList.clear();
        if (query.isEmpty()) {
            filteredList.addAll(postList);
        } else {
            String lq = query.toLowerCase();
            for (PostModel post : postList) {
                String name = post.getItemName() != null
                        ? post.getItemName().toLowerCase() : "";
                String desc = post.getItemDescription() != null
                        ? post.getItemDescription().toLowerCase() : "";
                String cat = post.getCategory() != null
                        ? post.getCategory().toLowerCase() : "";
                if (name.contains(lq) || desc.contains(lq)
                        || cat.contains(lq)) {
                    filteredList.add(post);
                }
            }
        }
        adapter.notifyDataSetChanged();
        tvNoResults.setVisibility(
                filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ═══════════════════════════════════════════════════════
    // 📡 Firestore Real-time Loading
    // ═══════════════════════════════════════════════════════

    private void loadPostsRealtime() {
        if (postListener != null) postListener.remove();

        postListener = db.collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this,
                                "Error loading posts: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (querySnapshot == null) return;

                    postList.clear();
                    for (DocumentSnapshot doc :
                            querySnapshot.getDocuments()) {
                        try {
                            PostModel post =
                                    doc.toObject(PostModel.class);
                            if (post != null) {
                                post.setId(doc.getId());

                                // Skip sold items from homepage
                                if (post.isSold()) continue;

                                // Fix old string timestamps
                                if (post.getTimestamp() == 0
                                        && doc.get("timestamp")
                                            instanceof String) {
                                    try {
                                        post.setTimestamp(Long.parseLong(
                                                (String) doc.get(
                                                        "timestamp")));
                                    } catch (NumberFormatException ign) {}
                                }

                                postList.add(post);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    // Sort newest first
                    Collections.sort(postList,
                            (a, b) -> Long.compare(
                                    b.getTimestamp(), a.getTimestamp()));

                    // Apply active filter
                    applyCategoryFilter();

                    if (!filteredList.isEmpty())
                        recyclerPosts.scrollToPosition(0);
                });
    }

    // 🔔 Real-time Firestore listener for notifications
    private void listenToNotifications() {
        if (notificationListener != null) notificationListener.remove();

        String email = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null
                ? com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getEmail() : null;

        if (email == null) return;

        notificationListener = db.collection("notifications")
                .whereEqualTo("recipient", email)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        return;
                    }

                    if (querySnapshot == null) return;

                    List<DocumentSnapshot> docs = new ArrayList<>(querySnapshot.getDocuments());
                    // Sort descending by timestamp in memory
                    Collections.sort(docs, (d1, d2) -> {
                        Object t1 = d1.get("timestamp");
                        Object t2 = d2.get("timestamp");
                        long ts1 = (t1 instanceof com.google.firebase.Timestamp) ? ((com.google.firebase.Timestamp) t1).toDate().getTime() : 0;
                        long ts2 = (t2 instanceof com.google.firebase.Timestamp) ? ((com.google.firebase.Timestamp) t2).toDate().getTime() : 0;
                        return Long.compare(ts2, ts1);
                    });

                    int newUnreadCount = 0;
                    DocumentSnapshot latestAnnouncement = null;

                    for (DocumentSnapshot doc : docs) {
                        Boolean read = doc.getBoolean("read");
                        if (read == null || !read) {
                            newUnreadCount++;
                            String type = doc.getString("type");
                            if (latestAnnouncement == null && ("announcement".equals(type) || "report-update".equals(type))) {
                                latestAnnouncement = doc;
                            }
                        }
                    }

                    // 🔥 Real-time Alert for new Announcement or Report Update
                    if (newUnreadCount > unseenNotifications && latestAnnouncement != null) {
                        final DocumentSnapshot finalAnnouncement = latestAnnouncement;
                        String title = finalAnnouncement.getString("title");
                        String msg = finalAnnouncement.getString("message");
                        String type = finalAnnouncement.getString("type");
                        String dialogTitle = "report-update".equals(type) ? "Report Update" : "Campus Announcement";
                        
                        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this)
                                .setTitle(dialogTitle)
                                .setMessage(title + "\n\n" + msg)
                                .setPositiveButton("OK", (dialog, which) -> {
                                    // Mark as read immediately
                                    db.collection("notifications")
                                            .document(finalAnnouncement.getId())
                                            .update("read", true);
                                });

                        // ✅ Extra Action for Reports: Message Seller
                        if ("report-update".equals(type)) {
                            String violatorEmail = finalAnnouncement.getString("violatorEmail");
                            String reporterEmail = finalAnnouncement.getString("reporterEmail");
                            String userEmail = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null
                                    ? com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getEmail() : null;

                            if (userEmail != null && userEmail.equals(reporterEmail) && violatorEmail != null) {
                                builder.setNeutralButton("Message Seller", (dialog, which) -> {
                                    Intent intent = new Intent(this, chattransactions.class);
                                    intent.putExtra("sellerEmail", violatorEmail);
                                    intent.putExtra("sellerName", "User " + violatorEmail.split("@")[0]);
                                    startActivity(intent);
                                    
                                    db.collection("notifications")
                                            .document(finalAnnouncement.getId())
                                            .update("read", true);
                                });
                            }
                        }

                        builder.show();
                    } else if (newUnreadCount > unseenNotifications) {
                        Toast.makeText(this, "🔔 New notification received!", Toast.LENGTH_SHORT).show();
                    }

                    unseenNotifications = newUnreadCount;
                });
    }

    private void onItemClick(PostModel post) {
        Intent intent = new Intent(this, marketplace.class);
        intent.putExtra("postId", post.getId());
        intent.putExtra("itemName", post.getItemName());
        intent.putExtra("itemPrice", post.getItemPrice());
        intent.putExtra("itemDescription", post.getItemDescription());
        intent.putExtra("imageUrl", post.getImageUrl());
        intent.putExtra("postedBy", post.getPostedBy());
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postListener != null) postListener.remove();
        if (notificationListener != null) notificationListener.remove();
    }
}
