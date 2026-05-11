package com.example.campustrade;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class EditProfile extends AppCompatActivity {

    private EditText etFullName, etEmail, etAddress, etSchoolId, etSection, etYearLevel;
    private Button btnSaveChanges;
    private ImageView btnBack;
    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.editprofileactivity);

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etAddress = findViewById(R.id.etAddress);
        etSchoolId = findViewById(R.id.etSchoolId);
        etSection = findViewById(R.id.etSection);
        etYearLevel = findViewById(R.id.etYearLevel);
        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        btnBack = findViewById(R.id.btnBack);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // 🔙 Back button
        btnBack.setOnClickListener(v -> finish());

        // 📥 Load current user data
        loadUserData();

        // 💾 Save changes
        btnSaveChanges.setOnClickListener(v -> saveProfileChanges());
    }

    private void loadUserData() {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        etFullName.setText(document.getString("fullname"));
                        etEmail.setText(document.getString("email"));
                        etAddress.setText(document.getString("address"));
                        etSchoolId.setText(document.getString("schoolId"));
                        etSection.setText(document.getString("section"));
                        etYearLevel.setText(document.getString("yearLevel"));
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show());
    }

    private void saveProfileChanges() {
        String fullname = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String schoolId = etSchoolId.getText().toString().trim();
        String section = etSection.getText().toString().trim();
        String yearLevel = etYearLevel.getText().toString().trim();

        // 🛑 Validation
        if (fullname.isEmpty() || email.isEmpty() || address.isEmpty() ||
                schoolId.isEmpty() || section.isEmpty() || yearLevel.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!email.endsWith("@bisu.edu.ph")) {
            Toast.makeText(this, "Email must end with @bisu.edu.ph", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ Update Firestore
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullname", fullname);
        updates.put("email", email);
        updates.put("address", address);
        updates.put("schoolId", schoolId);
        updates.put("section", section);
        updates.put("yearLevel", yearLevel);

        DocumentReference userRef = db.collection("users").document(userId);
        userRef.update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    saveNotification();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show());
    }

    private void saveNotification() {
        db.collection("notifications").add(new HashMap<String, Object>() {{
            put("userId", userId);
            put("title", "Profile Updated");
            put("body", "Your profile details were updated on " +
                    DateFormat.getDateInstance().format(new Date()));
            put("type", "profileUpdate");
            put("read", false);
            put("timestamp", System.currentTimeMillis());
        }});
    }
}
