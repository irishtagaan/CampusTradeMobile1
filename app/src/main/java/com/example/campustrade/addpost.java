package com.example.campustrade;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.campustrade.ai.ImageCategoryClassifier;
import com.example.campustrade.ai.PriceSuggestionEngine;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class addpost extends AppCompatActivity {

    private EditText etItemName, etItemPrice, etItemDescription;
    private ImageView imgItemPreview;
    private Button btnPostItem, btnAttachImage;
    private Spinner spinnerCategory;
    private Uri selectedImageUri = null;

    // 🧠 AI Components
    private LinearLayout aiCategoryContainer, aiPriceContainer;
    private TextView tvAiCategoryLabel, tvPriceSuggestion, tvPriceInsight;
    private ProgressBar progressAiCategory, progressAiPrice;
    private ImageCategoryClassifier categoryClassifier;
    private PriceSuggestionEngine priceEngine;
    private Handler mainHandler;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private ProgressDialog progressDialog;
    private Cloudinary cloudinary;

    // ✅ Image Picker
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    imgItemPreview.setImageURI(selectedImageUri);

                    // 🧠 Trigger AI image classification
                    classifyImageWithAI();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.addpostactivity);

        // Core UI
        etItemName = findViewById(R.id.etItemName);
        etItemPrice = findViewById(R.id.etItemPrice);
        etItemDescription = findViewById(R.id.etItemDescription);
        imgItemPreview = findViewById(R.id.imgItemPreview);
        btnPostItem = findViewById(R.id.btnPostItem);
        btnAttachImage = findViewById(R.id.btnAttachImage);
        spinnerCategory = findViewById(R.id.spinnerCategory);

        // 🧠 AI UI
        aiCategoryContainer = findViewById(R.id.aiCategoryContainer);
        aiPriceContainer = findViewById(R.id.aiPriceContainer);
        tvAiCategoryLabel = findViewById(R.id.tvAiCategoryLabel);
        tvPriceSuggestion = findViewById(R.id.tvPriceSuggestion);
        tvPriceInsight = findViewById(R.id.tvPriceInsight);
        progressAiCategory = findViewById(R.id.progressAiCategory);
        progressAiPrice = findViewById(R.id.progressAiPrice);

        // ✅ Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // ✅ Cloudinary
        cloudinary = CloudinaryManager.getInstance(this);

        // 🧠 AI Engines
        categoryClassifier = new ImageCategoryClassifier(this);
        priceEngine = new PriceSuggestionEngine(this);
        mainHandler = new Handler(Looper.getMainLooper());

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);

        // ✅ Setup category spinner
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                ImageCategoryClassifier.CATEGORIES);
        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        // ✅ Listen for category changes → trigger price suggestion
        spinnerCategory.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent,
                                       View view, int pos, long id) {
                fetchPriceSuggestion();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });

        // ✅ Listen for item name changes → refresh price suggestion
        etItemName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,
                    int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s,
                    int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                // Debounce: wait 1 second after typing stops
                mainHandler.removeCallbacksAndMessages("price");
                mainHandler.postDelayed(() -> fetchPriceSuggestion(),
                        1000);
            }
        });

        btnAttachImage.setOnClickListener(v -> openImagePicker());
        btnPostItem.setOnClickListener(v -> uploadPost());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    // ═══════════════════════════════════════════════════════
    // 🧠 AI Feature 1: Image Auto-Categorization
    // ═══════════════════════════════════════════════════════

    private void classifyImageWithAI() {
        if (selectedImageUri == null) return;

        // Show loading state
        aiCategoryContainer.setVisibility(View.VISIBLE);
        progressAiCategory.setVisibility(View.VISIBLE);
        tvAiCategoryLabel.setText("🧠 AI analyzing image...");

        categoryClassifier.classifyImage(selectedImageUri,
                new ImageCategoryClassifier.ClassificationCallback() {
            @Override
            public void onResult(String productName, String category, float confidence) {
                mainHandler.post(() -> {
                    progressAiCategory.setVisibility(View.GONE);

                    String emoji = ImageCategoryClassifier
                            .getCategoryEmoji(category);
                    
                    // Show detected category and item name
                    tvAiCategoryLabel.setText(
                            "🧠 Identified: " + emoji + " " + productName);

                    // 🎯 Auto-fill the Item Name field
                    if (!productName.equals("Item")) {
                        etItemName.setText(productName);
                        // Trigger price suggestion automatically
                        fetchPriceSuggestion();
                    }

                    // Auto-select category in spinner
                    int idx = ImageCategoryClassifier
                            .getCategoryIndex(category);
                    spinnerCategory.setSelection(idx);

                    Toast.makeText(addpost.this,
                            "AI classified as: " + productName,
                            Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    progressAiCategory.setVisibility(View.GONE);
                    // Show the EXACT error on screen
                    tvAiCategoryLabel.setText(
                            "🧠 Error: " + error);
                });
            }
        });
    }

    // ═══════════════════════════════════════════════════════
    // 💰 AI Feature 2: Price Suggestion
    // ═══════════════════════════════════════════════════════

    private void fetchPriceSuggestion() {
        String category = spinnerCategory.getSelectedItem() != null
                ? spinnerCategory.getSelectedItem().toString() : "";
        String itemName = etItemName.getText().toString().trim();

        if (category.isEmpty()) return;

        // Show loading
        aiPriceContainer.setVisibility(View.VISIBLE);
        progressAiPrice.setVisibility(View.VISIBLE);
        tvPriceSuggestion.setText("💰 Getting price suggestion...");
        tvPriceInsight.setText("");

        priceEngine.getSuggestion(category, itemName,
                new PriceSuggestionEngine.PriceSuggestionCallback() {
            @Override
            public void onResult(PriceSuggestionEngine.PriceSuggestion s) {
                mainHandler.post(() -> {
                    progressAiPrice.setVisibility(View.GONE);

                    if (s.hasData) {
                        tvPriceSuggestion.setText(
                                "💰 " + s.getDisplayText());
                    } else {
                        tvPriceSuggestion.setText(
                                "💰 AI Estimated Price");
                    }

                    if (s.aiInsight != null && !s.aiInsight.isEmpty()) {
                        tvPriceInsight.setVisibility(View.VISIBLE);
                        tvPriceInsight.setText("🤖 " + s.aiInsight);
                    } else {
                        tvPriceInsight.setVisibility(View.GONE);
                    }
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    progressAiPrice.setVisibility(View.GONE);
                    tvPriceSuggestion.setText(
                            "💰 Price suggestion unavailable");
                    tvPriceInsight.setVisibility(View.GONE);
                });
            }
        });
    }

    // ═══════════════════════════════════════════════════════
    // 📤 Upload Post (with AI category data)
    // ═══════════════════════════════════════════════════════

    private void uploadPost() {
        String name = etItemName.getText().toString().trim();
        String price = etItemPrice.getText().toString().trim();
        String desc = etItemDescription.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem() != null
                ? spinnerCategory.getSelectedItem().toString() : "Others";

        if (name.isEmpty() || price.isEmpty() || desc.isEmpty()) {
            Toast.makeText(this, "Please fill all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedImageUri == null) {
            Toast.makeText(this, "Please attach an image",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        progressDialog.setMessage("Uploading item...");
        progressDialog.show();

        new Thread(() -> {
            try {
                // ✅ Convert URI to File path
                String filePath = FileUtils.getPath(this, selectedImageUri);
                if (filePath == null) {
                    runOnUiThread(() -> {
                        progressDialog.dismiss();
                        Toast.makeText(this, "Failed to get file path",
                                Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                // ✅ Upload image to Cloudinary
                Map uploadResult = cloudinary.uploader().upload(
                        new File(filePath), ObjectUtils.emptyMap());
                String imageUrl = uploadResult.get("secure_url").toString();

                // ✅ Save post details to Firestore (with AI category)
                HashMap<String, Object> postMap = new HashMap<>();
                postMap.put("itemName", name);
                postMap.put("itemPrice", price);
                postMap.put("itemDescription", desc);
                postMap.put("imageUrl", imageUrl);
                postMap.put("postedBy", currentUser.getEmail());
                postMap.put("sellerUid", currentUser.getUid());
                postMap.put("isSold", false);
                postMap.put("timestamp", System.currentTimeMillis());
                postMap.put("category", category); // 🧠 AI category

                db.collection("posts").add(postMap)
                        .addOnSuccessListener(docRef -> {
                            progressDialog.dismiss();
                            Toast.makeText(addpost.this,
                                    "Item posted successfully!",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            progressDialog.dismiss();
                            Toast.makeText(addpost.this,
                                    "Failed: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Upload failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }
}
