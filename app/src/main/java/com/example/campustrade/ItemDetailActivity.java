package com.example.campustrade;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ItemDetailActivity extends AppCompatActivity {

    private TextView tvItemName, tvItemPrice, tvItemStatus;
    private ImageView imgItem;
    private Button btnToggleStatus;
    private FirebaseFirestore db;
    private String itemId;
    private boolean isSold;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);

        tvItemName = findViewById(R.id.tvItemName);
        tvItemPrice = findViewById(R.id.tvItemPrice);
        tvItemStatus = findViewById(R.id.tvItemStatus);
        imgItem = findViewById(R.id.imgItem);
        btnToggleStatus = findViewById(R.id.btnToggleStatus);

        db = FirebaseFirestore.getInstance();
        itemId = getIntent().getStringExtra("itemId");

        loadItemDetails();

        btnToggleStatus.setOnClickListener(v -> toggleItemStatus());
    }

    private void loadItemDetails() {
        db.collection("posts").document(itemId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String name = doc.getString("itemName");
                        String price = doc.getString("itemPrice");
                        String imageUrl = doc.getString("imageUrl");
                        isSold = doc.getBoolean("isSold") != null && doc.getBoolean("isSold");

                        tvItemName.setText(name);
                        tvItemPrice.setText("₱" + price);
                        tvItemStatus.setText(isSold ? "Status: Sold" : "Status: Available");
                        btnToggleStatus.setText(isSold ? "Mark as Available" : "Mark as Sold");

                        Glide.with(this)
                                .load(imageUrl)
                                .placeholder(R.drawable.imageplaceholder)
                                .into(imgItem);
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to load item", Toast.LENGTH_SHORT).show());
    }

    private void toggleItemStatus() {
        boolean newStatus = !isSold;
        DocumentReference docRef = db.collection("posts").document(itemId);
        docRef.update("isSold", newStatus)
                .addOnSuccessListener(aVoid -> {
                    isSold = newStatus;
                    tvItemStatus.setText(isSold ? "Status: Sold" : "Status: Available");
                    btnToggleStatus.setText(isSold ? "Mark as Available" : "Mark as Sold");
                    Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to update", Toast.LENGTH_SHORT).show());
    }
}
