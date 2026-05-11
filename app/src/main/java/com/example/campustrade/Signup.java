package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class Signup extends AppCompatActivity {

    EditText etFullName, etYearLevel, etSection, etSchoolId, etEmail, etOtp, etAddress, etPassword;
    Button btnJoinNow, btnBackToLogin;
    String generatedOtp = "";

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.signupactivity);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize fields
        etFullName = findViewById(R.id.etFullName);
        etYearLevel = findViewById(R.id.etYearLevel);
        etSection = findViewById(R.id.etSection);
        etSchoolId = findViewById(R.id.etSchoolId);
        etEmail = findViewById(R.id.etEmail);
        etOtp = findViewById(R.id.etOtp);
        etAddress = findViewById(R.id.etAddress);
        etPassword = findViewById(R.id.etPassword);
        btnJoinNow = findViewById(R.id.btnJoinNow);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);

        // 🔹 Automatically generate OTP once BISU email is entered
        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String email = s.toString().trim();
                if (email.endsWith("@bisu.edu.ph")) {
                    generatedOtp = generateOtp();
                    Toast.makeText(Signup.this, "OTP sent to your BISU email: " + generatedOtp, Toast.LENGTH_LONG).show();
                    // 🔸 Later you can actually send this OTP via Firebase Cloud Function or Email API
                }
            }
        });

        // 🔹 Join Now button
        btnJoinNow.setOnClickListener(v -> {
            String fullName = etFullName.getText().toString().trim();
            String yearLevel = etYearLevel.getText().toString().trim();
            String section = etSection.getText().toString().trim();
            String schoolId = etSchoolId.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String otp = etOtp.getText().toString().trim();
            String address = etAddress.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            // Validate fields
            if (fullName.isEmpty() || yearLevel.isEmpty() || section.isEmpty() ||
                    schoolId.isEmpty() || email.isEmpty() || otp.isEmpty() ||
                    address.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.endsWith("@bisu.edu.ph")) {
                Toast.makeText(this, "Please use your official BISU email", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!otp.equals(generatedOtp)) {
                Toast.makeText(this, "Incorrect OTP. Please try again.", Toast.LENGTH_SHORT).show();
                return;
            }

            // 🔹 Register user with Firebase Auth
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Store user details in Firestore
                            Map<String, Object> user = new HashMap<>();
                            user.put("fullName", fullName);
                            user.put("yearLevel", yearLevel);
                            user.put("section", section);
                            user.put("schoolId", schoolId);
                            user.put("email", email);
                            user.put("address", address);

                            db.collection("users").document(email)
                                    .set(user)
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(Signup.this, "Account created successfully!", Toast.LENGTH_SHORT).show();

                                        // Redirect to homepage
                                        Intent intent = new Intent(Signup.this, homepage.class);
                                        intent.putExtra("userEmail", email);
                                        startActivity(intent);
                                        finish();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(Signup.this, "Failed to save data: " + e.getMessage(), Toast.LENGTH_LONG).show());
                        } else {
                            if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                                Toast.makeText(Signup.this, "This BISU email is already registered.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(Signup.this, "Signup failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        });

        // 🔹 Back to login
        btnBackToLogin.setOnClickListener(v -> {
            startActivity(new Intent(Signup.this, LoginActivity.class));
            finish();
        });
    }

    // Generate random 4-digit OTP
    private String generateOtp() {
        Random random = new Random();
        int otp = 1000 + random.nextInt(9000);
        return String.valueOf(otp);
    }
}
