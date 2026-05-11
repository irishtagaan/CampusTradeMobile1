package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class marketplace extends AppCompatActivity {

    private ImageView itemImage;
    private TextView itemName, itemPrice, itemDescription, postedBy, timePosted, itemStatus, tvItemCategory;
    private MaterialButton messageSellerBtn, reportSellerBtn;

    private FirebaseFirestore db;
    private String sellerUid = "";
    private String sellerEmail = "";
    private String sellerFullName = "";
    private String itemId = "";

    private boolean sellerLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.marketplaceactivity);

        db = FirebaseFirestore.getInstance();

        itemImage = findViewById(R.id.itemImage);
        itemName = findViewById(R.id.itemName);
        itemPrice = findViewById(R.id.itemPrice);
        itemDescription = findViewById(R.id.itemDescription);
        postedBy = findViewById(R.id.postedBy);
        timePosted = findViewById(R.id.timePosted);
        itemStatus = findViewById(R.id.itemStatus);
        tvItemCategory = findViewById(R.id.tvItemCategory);
        messageSellerBtn = findViewById(R.id.messageSellerBtn);
        reportSellerBtn = findViewById(R.id.reportSellerBtn);

        // ✅ Get the item ID
        Intent intent = getIntent();
        itemId = intent.getStringExtra("postId");

        if (itemId != null && !itemId.isEmpty()) {
            loadItemDetails(itemId);
        } else {
            Toast.makeText(this, "No item found!", Toast.LENGTH_SHORT).show();
            finish();
        }

        // 💬 Message Seller
        messageSellerBtn.setOnClickListener(v -> {
            if (!sellerLoaded) {
                Toast.makeText(this, "Seller info not loaded yet!", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent chatIntent = new Intent(marketplace.this, chattransactions.class);
            chatIntent.putExtra("sellerUid", sellerUid);
            chatIntent.putExtra("sellerEmail", sellerEmail);
            chatIntent.putExtra("sellerName", sellerFullName);
            chatIntent.putExtra("itemName", itemName.getText().toString());
            startActivity(chatIntent);
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        // 🚨 Report Seller
        reportSellerBtn.setOnClickListener(v -> {
            if (!sellerLoaded) {
                Toast.makeText(this, "Seller info not loaded yet!", Toast.LENGTH_SHORT).show();
                return;
            }

            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
            builder.setTitle("Report Seller");

            final EditText input = new EditText(this);
            input.setHint("Enter reason for report");
            builder.setView(input);

            builder.setPositiveButton("Submit", (dialog, which) -> {
                String reason = input.getText().toString().trim();
                if (reason.isEmpty()) {
                    Toast.makeText(this, "Please provide a reason.", Toast.LENGTH_SHORT).show();
                    return;
                }

                long timestamp = System.currentTimeMillis();

                HashMap<String, Object> report = new HashMap<>();
                report.put("reportedSellerUid", sellerUid);
                report.put("reportedSellerEmail", sellerEmail);
                report.put("reportedSellerName", sellerFullName);
                report.put("reportedByUid", FirebaseAuth.getInstance().getCurrentUser().getUid());
                report.put("reportedByEmail", FirebaseAuth.getInstance().getCurrentUser().getEmail());
                report.put("reason", reason);
                report.put("timestamp", timestamp);
                report.put("itemName", itemName.getText().toString());
                report.put("itemId", itemId);

                db.collection("reports")
                        .add(report)
                        .addOnSuccessListener(doc ->
                                Toast.makeText(this, "Report submitted successfully.", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Failed to submit report: " + e.getMessage(), Toast.LENGTH_LONG).show());
            });

            builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
            builder.show();
        });
    }

    // 🔹 Load item data
    private void loadItemDetails(String itemId) {
        db.collection("posts").document(itemId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        bindData(document);
                    } else {
                        Toast.makeText(this, "Item not found.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading item: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // 🔹 Bind Firestore data
    private void bindData(DocumentSnapshot document) {
        String name = document.getString("itemName");
        String price = document.getString("itemPrice");
        String description = document.getString("itemDescription");
        sellerUid = document.getString("sellerUid");
        sellerEmail = document.getString("postedBy");
        Long timestamp = document.getLong("timestamp");
        Boolean isSold = document.getBoolean("isSold");
        String imageUrl = document.getString("imageUrl");
        String category = document.getString("category");

        itemName.setText(name != null ? name : "No Name");
        itemPrice.setText(price != null ? "₱" + price : "₱0");
        itemDescription.setText(description != null ? description : "No description available");
        postedBy.setText("Posted by: " + (sellerEmail != null ? sellerEmail : "Unknown"));
        itemStatus.setText(isSold != null && isSold ? "Status: Sold" : "Status: Available");

        // 🏷️ Show category badge
        if (category != null && !category.isEmpty()) {
            String emoji = com.example.campustrade.ai.ImageCategoryClassifier.getCategoryEmoji(category);
            tvItemCategory.setText(emoji + " " + category);
            tvItemCategory.setVisibility(android.view.View.VISIBLE);
        }

        // 🕒 Format time posted
        if (timestamp != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
            timePosted.setText("Posted on: " + sdf.format(new Date(timestamp)));
        } else {
            timePosted.setText("Posted on: Unknown");
        }

        // 🖼️ Image
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.imageplaceholder)
                    .error(R.drawable.campustradelogo)
                    .into(itemImage);
        } else {
            itemImage.setImageResource(R.drawable.imageplaceholder);
        }

        // 🧠 Fetch Seller Full Name (with fallback)
        if (sellerUid != null && !sellerUid.isEmpty()) {
            db.collection("users").document(sellerUid)
                    .get()
                    .addOnSuccessListener(userDoc -> {
                        if (userDoc.exists()) {
                            sellerFullName = userDoc.getString("fullname");
                            if (sellerFullName != null && !sellerFullName.isEmpty()) {
                                postedBy.setText("Posted by: " + sellerFullName);
                            }
                        } else {
                            sellerFullName = sellerEmail; // fallback if user doc not found
                        }

                        // ✅ Always enable buttons
                        sellerLoaded = true;
                    })
                    .addOnFailureListener(e -> {
                        sellerFullName = sellerEmail; // fallback
                        sellerLoaded = true;
                    });
        } else {
            // ✅ Fallback if sellerUid missing
            sellerFullName = sellerEmail;
            sellerLoaded = true;
        }
    }
}
