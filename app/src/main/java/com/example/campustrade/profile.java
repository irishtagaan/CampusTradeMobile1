package com.example.campustrade;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Map;

public class profile extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 101;

    private RecyclerView recyclerView;
    private MyItemsRecyclerAdapter adapter;
    private ArrayList<item> myItems;
    private TextView tvName, tvEmail, tvSchoolId, tvYearLevel, tvSection, tvAddress;
    private ImageButton btnSettings, btnHome;
    private ImageView btnNotifications, btnMessages, imgProfilePhoto;
    private FloatingActionButton btnAddItem;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private Cloudinary cloudinary;
    private ProgressDialog progressDialog;
    private Uri selectedImageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.profileactivity);

        // 🔹 Firebase initialization
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // 🔹 Cloudinary configuration
        cloudinary = CloudinaryManager.getInstance(this);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Uploading profile image...");
        progressDialog.setCancelable(false);

        // 🔹 Initialize UI components
        tvName = findViewById(R.id.tvProfileName);
        tvEmail = findViewById(R.id.tvProfileEmail);
        tvSchoolId = findViewById(R.id.tvSchoolId);
        tvYearLevel = findViewById(R.id.tvYearLevel);
        tvSection = findViewById(R.id.tvSection);
        tvAddress = findViewById(R.id.tvAddress);
        btnSettings = findViewById(R.id.btnSettings);
        btnHome = findViewById(R.id.btnHome);
        btnAddItem = findViewById(R.id.btnAddItem);
        recyclerView = findViewById(R.id.recyclerMyItems);
        btnNotifications = findViewById(R.id.btnNotifications);
        btnMessages = findViewById(R.id.btnMessages);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // ✅ Initialize adapter and RecyclerView
        myItems = new ArrayList<>();
        adapter = new MyItemsRecyclerAdapter(this, myItems);
        recyclerView.setAdapter(adapter);

        // Handle item click to open details
        adapter.setOnItemClickListener(selectedItem -> {
            Intent intent = new Intent(profile.this, ItemDetailActivity.class);
            intent.putExtra("itemId", selectedItem.getItemId());
            startActivity(intent);
        });

        // Handle Mark as Sold
        adapter.setOnMarkSoldListener((selectedItem, position) -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Mark as Sold")
                    .setMessage("Are you sure you want to mark \"" + selectedItem.getName() + "\" as sold?\n\nThis will remove it from the marketplace but keep it in your records.")
                    .setPositiveButton("Yes, Mark Sold", (dialog, which) -> {
                        db.collection("posts").document(selectedItem.getItemId())
                                .update("isSold", true)
                                .addOnSuccessListener(aVoid -> {
                                    selectedItem.setSold(true);
                                    adapter.notifyItemChanged(position);
                                    Toast.makeText(this, "Item marked as sold.", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // Load Firestore data
        loadUserData();
        loadUserItems();

        // ⚙️ Settings popup
        btnSettings.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(profile.this, btnSettings);
            popup.getMenuInflater().inflate(R.menu.menu_profile, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_change_password) {
                    startActivity(new Intent(profile.this, changepass.class));
                    return true;

                } else if (item.getItemId() == R.id.action_logout) {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(profile.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                    return true;

                } else if (item.getItemId() == R.id.action_about_us) {  // 👈 NEW OPTION
                    Intent intent = new Intent(profile.this, AboutUs.class);
                    startActivity(intent);
                    return true;
                }
                return false;
            });
            popup.show();
        });


        // 🏠 Home navigation
        btnHome.setOnClickListener(view -> safeNavigate(homepage.class, "Home"));

        // ➕ Add Item
        btnAddItem.setOnClickListener(view -> safeNavigate(addpost.class, "Add Post"));

        // 🔔 Notifications
        btnNotifications.setOnClickListener(v -> safeNavigate(NotificationActivity.class, "Notifications"));

        // 💬 Messages
        btnMessages.setOnClickListener(v -> safeNavigate(messages.class, "Messages"));

        // 📸 Upload new profile image
        imgProfilePhoto.setOnClickListener(v -> openGallery());
    }

    // ✅ Safe navigation helper
    private void safeNavigate(Class<?> target, String pageName) {
        try {
            Intent intent = new Intent(profile.this, target);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } catch (Exception e) {
            Toast.makeText(profile.this, pageName + " page is not available.", Toast.LENGTH_SHORT).show();
            Log.e("ProfileActivity", "Navigation error to " + pageName + ": " + e.getMessage());
        }
    }

    // 🔹 Load user info from Firestore
    private void loadUserData() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String email = user.getEmail();
        if (email == null) {
            Toast.makeText(this, "No email found", Toast.LENGTH_SHORT).show();
            return;
        }

        tvEmail.setText(email);

        db.collection("users").document(email).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String fullName = snapshot.getString("fullName");
                        String yearLevel = snapshot.getString("yearLevel");
                        String section = snapshot.getString("section");
                        String schoolId = snapshot.getString("schoolId");
                        String address = snapshot.getString("address");
                        String profileImageUrl = snapshot.getString("profileImageUrl");

                        tvName.setText(fullName != null ? fullName : "No Name");
                        tvYearLevel.setText("Year Level: " + (yearLevel != null ? yearLevel : "N/A"));
                        tvSection.setText("Section: " + (section != null ? section : "N/A"));
                        tvSchoolId.setText("School ID: " + (schoolId != null ? schoolId : "N/A"));
                        tvAddress.setText("Address: " + (address != null ? address : "N/A"));

                        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(profileImageUrl)
                                    .placeholder(R.drawable.profileplaceholder)
                                    .error(R.drawable.profileplaceholder)
                                    .into(imgProfilePhoto);
                        } else {
                            imgProfilePhoto.setImageResource(R.drawable.profileplaceholder);
                        }

                    } else {
                        Toast.makeText(this, "No user data found.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("ProfileActivity", "Error loading data: " + e.getMessage());
                    Toast.makeText(this, "Failed to load profile.", Toast.LENGTH_SHORT).show();
                });
    }

    // Load user's posted items from Firestore
    private void loadUserItems() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        String userEmail = user.getEmail();
        String userUid = user.getUid();
        String displayName = user.getDisplayName();
        if (userEmail == null) return;

        Log.d("ProfileActivity", "Loading items for email=" + userEmail + " uid=" + userUid + " displayName=" + displayName);

        myItems.clear();

        // Fetch ALL posts and match client-side to catch every variant
        db.collection("posts")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    Log.d("ProfileActivity", "Total posts in DB: " + querySnapshot.size());

                    for (DocumentSnapshot doc : querySnapshot) {
                        try {
                            String postedBy = doc.getString("postedBy");
                            String sellerUid = doc.getString("sellerUid");
                            String sellerEmail = doc.getString("sellerEmail");

                            boolean isMyPost = false;

                            // Match by email
                            if (userEmail.equalsIgnoreCase(postedBy != null ? postedBy : "")) isMyPost = true;
                            // Match by UID
                            if (userUid.equals(sellerUid != null ? sellerUid : "")) isMyPost = true;
                            // Match by sellerEmail field (if exists)
                            if (userEmail.equalsIgnoreCase(sellerEmail != null ? sellerEmail : "")) isMyPost = true;

                            if (isMyPost) {
                                addItemFromDoc(doc, userEmail);
                                Log.d("ProfileActivity", "MATCHED item: " + doc.getId() + " name=" + doc.getString("itemName"));
                            }
                        } catch (Exception e) {
                            Log.e("ProfileActivity", "Error parsing doc " + doc.getId() + ": " + e.getMessage());
                        }
                    }

                    adapter.notifyDataSetChanged();
                    Log.d("ProfileActivity", "Total items loaded: " + myItems.size());

                    if (myItems.isEmpty()) {
                        Toast.makeText(this, "No items posted yet.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("ProfileActivity", "Error loading user items: " + e.getMessage());
                    Toast.makeText(this, "Failed to load your items.", Toast.LENGTH_LONG).show();
                });
    }

    private void addItemFromDoc(DocumentSnapshot doc, String userEmail) {
        String name = doc.getString("itemName");
        if (name == null) name = "Unnamed Item";
        
        String price = doc.getString("itemPrice");
        if (price == null) {
            // Price might be stored as a number
            Object priceObj = doc.get("itemPrice");
            price = priceObj != null ? String.valueOf(priceObj) : "0";
        }

        // Safely read isSold - might be Boolean, String, or missing
        boolean isSold = false;
        Object soldObj = doc.get("isSold");
        if (soldObj instanceof Boolean) {
            isSold = (Boolean) soldObj;
        } else if (soldObj instanceof String) {
            isSold = "true".equalsIgnoreCase((String) soldObj);
        }

        String imageUrl = doc.getString("imageUrl");
        if (imageUrl == null) imageUrl = "";

        myItems.add(new item(
                name,
                "₱" + price,
                isSold,
                imageUrl,
                userEmail,
                doc.getId()
        ));
    }

    // Open gallery
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            if (selectedImageUri != null) {
                uploadImageToCloudinary(selectedImageUri);
            }
        }
    }

    // ☁️ Upload to Cloudinary
    private void uploadImageToCloudinary(Uri imageUri) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        progressDialog.show();

        new Thread(() -> {
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Map uploadResult = cloudinary.uploader().upload(inputStream, ObjectUtils.emptyMap());
                String imageUrl = (String) uploadResult.get("secure_url");

                db.collection("users").document(user.getEmail())
                        .update("profileImageUrl", imageUrl)
                        .addOnSuccessListener(aVoid -> {
                            runOnUiThread(() -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "Profile image updated!", Toast.LENGTH_SHORT).show();
                                Glide.with(this).load(imageUrl).into(imgProfilePhoto);
                            });
                        })
                        .addOnFailureListener(e -> runOnUiThread(() -> {
                            progressDialog.dismiss();
                            Toast.makeText(this, "Failed to update profile image.", Toast.LENGTH_SHORT).show();
                        }));

            } catch (IOException e) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}
