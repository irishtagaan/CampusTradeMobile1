package com.example.campustrade;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.view.Gravity;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Color;
import android.widget.Toast;
import android.database.Cursor;
import androidx.appcompat.app.AlertDialog;

import com.bumptech.glide.Glide;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.InputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class chattransactions extends AppCompatActivity {

    private TextView tvChatHeader;
    private EditText etMessage;
    private ImageButton btnSend, btnAttach;
    private LinearLayout chatContainer;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String currentUserEmail, receiverEmail, receiverName;
    private ListenerRegistration chatListener;

    private static final int PICK_IMAGE_REQUEST = 100;

    // Cloudinary Client
    private Cloudinary cloudinary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.chattransaction);

        // Connect to XML
        tvChatHeader = findViewById(R.id.tvChatHeader);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnAttach = findViewById(R.id.btnAttach);
        chatContainer = findViewById(R.id.chatContainer);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Initialize Cloudinary
        cloudinary = CloudinaryManager.getInstance(this);

        // Permission
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                101
        );

        // Current user check
        if (auth.getCurrentUser() != null) {
            currentUserEmail = auth.getCurrentUser().getEmail();
        } else {
            Toast.makeText(this, "You must be logged in to chat.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Receiver info
        receiverEmail = getIntent().getStringExtra("sellerEmail");
        receiverName = getIntent().getStringExtra("sellerName");

        if (receiverEmail == null || receiverEmail.isEmpty()) {
            Toast.makeText(this, "Seller info missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvChatHeader.setText(
                (receiverName != null && !receiverName.isEmpty())
                        ? receiverName
                        : receiverEmail
        );

        // Send text message
        btnSend.setOnClickListener(v -> {
            String messageText = etMessage.getText().toString().trim();
            if (!messageText.isEmpty()) {
                sendMessage(messageText, null);
                etMessage.setText("");
            }
        });

        // Attach image
        btnAttach.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });

        listenForMessages();
    }

    private String getChatId() {
        return (currentUserEmail.compareTo(receiverEmail) < 0)
                ? currentUserEmail + "_" + receiverEmail
                : receiverEmail + "_" + currentUserEmail;
    }

    private void sendMessage(String textMessage, String imageUrl) {
        String chatId = getChatId();
        long timestamp = new Date().getTime();

        Map<String, Object> messageData = new HashMap<>();
        messageData.put("sender", currentUserEmail);
        messageData.put("receiver", receiverEmail);
        messageData.put("timestamp", timestamp);

        if (textMessage != null) messageData.put("message", textMessage);
        if (imageUrl != null) messageData.put("imageUrl", imageUrl);

        db.collection("messages")
                .document(chatId)
                .collection("chats")
                .add(messageData)
                .addOnSuccessListener(doc -> {
                    Map<String, Object> chatMeta = new HashMap<>();
                    chatMeta.put("participants", java.util.Arrays.asList(currentUserEmail, receiverEmail));
                    chatMeta.put("lastMessage", (textMessage != null) ? textMessage : "📷 Photo");
                    chatMeta.put("timestamp", timestamp);

                    db.collection("messages").document(chatId).set(chatMeta);
                });
    }

    private void listenForMessages() {
        String chatId = getChatId();

        chatListener = db.collection("messages")
                .document(chatId)
                .collection("chats")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    chatContainer.removeAllViews();

                    for (QueryDocumentSnapshot doc : value) {
                        String sender = doc.getString("sender");
                        String msg = doc.getString("message");
                        String imgUrl = doc.getString("imageUrl");

                        boolean isCurrentUser = sender.equals(currentUserEmail);

                        if (msg != null) addMessageBubble(msg, isCurrentUser);
                        if (imgUrl != null) addImageBubble(imgUrl, isCurrentUser);
                    }
                });
    }

    private void addMessageBubble(String message, boolean isCurrentUser) {
        TextView textView = new TextView(this);
        textView.setText(message);
        textView.setTextSize(16);
        textView.setTextColor(Color.WHITE);
        textView.setPadding(24, 16, 24, 16);

        GradientDrawable bubble = new GradientDrawable();
        bubble.setCornerRadius(30f);
        bubble.setColor(isCurrentUser ? Color.parseColor("#7B1FA2") : Color.parseColor("#9C27B0"));
        textView.setBackground(bubble);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(8, 8, 8, 8);
        params.gravity = isCurrentUser ? Gravity.END : Gravity.START;
        textView.setLayoutParams(params);

        chatContainer.addView(textView);
    }

    private void addImageBubble(String imageUrl, boolean isCurrentUser) {
        android.widget.ImageView imageView = new android.widget.ImageView(this);
        Glide.with(this).load(imageUrl).into(imageView);
        imageView.setAdjustViewBounds(true);
        imageView.setMaxWidth(350); // ⭐ Responsive width
        imageView.setPadding(18, 18, 18, 18);

        // 🟣 Same bubble style as text
        GradientDrawable bubble = new GradientDrawable();
        bubble.setCornerRadius(30f);
        bubble.setColor(isCurrentUser ? Color.parseColor("#7B1FA2") : Color.parseColor("#9C27B0"));
        imageView.setBackground(bubble);

        // 📌 Alignment
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(8, 8, 8, 8);
        params.gravity = isCurrentUser ? Gravity.END : Gravity.START;
        imageView.setLayoutParams(params);

        // 🔍 IMAGE CLICK → FULLSCREEN PREVIEW
        imageView.setOnClickListener(v -> {
            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(chattransactions.this);
            android.widget.ImageView fullImage = new android.widget.ImageView(chattransactions.this);
            Glide.with(chattransactions.this).load(imageUrl).into(fullImage);
            fullImage.setAdjustViewBounds(true);

            builder.setView(fullImage)
                    .setCancelable(true)
                    .show();
        });

        chatContainer.addView(imageView);
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show();

            new Thread(() -> {
                try {
                    InputStream inputStream = getContentResolver().openInputStream(imageUri);
                    String fileName = getFileName(imageUri);

                    Map uploadResult = cloudinary.uploader().upload(inputStream, ObjectUtils.asMap(
                            "public_id", fileName
                    ));
                    String imageUrl = (String) uploadResult.get("secure_url");

                    runOnUiThread(() -> sendMessage(null, imageUrl));
                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(chattransactions.this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
                }
            }).start();
        }
    }

    private String getFileName(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        cursor.moveToFirst();
        String fileName = cursor.getString(nameIndex);
        cursor.close();
        return fileName;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatListener != null) chatListener.remove();
    }
}
