package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    EditText etEmail, etSchoolId, etPassword;
    Button btnSignUp, btnLogin;
    TextView tvForgotPassword;

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // 🔹 For login attempts
    private int loginAttempts = 3;
    private boolean isLocked = false;
    private CountDownTimer lockTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.loginactivity);

        // 🔹 Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // 🔹 Initialize views
        etEmail = findViewById(R.id.etEmail);
        etSchoolId = findViewById(R.id.etSchoolId);
        etPassword = findViewById(R.id.etPassword);
        btnSignUp = findViewById(R.id.btnSignUp);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // 🔹 SIGN UP button
        btnSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, Signup.class);
            startActivity(intent);
        });

        // 🔹 LOG IN button
        btnLogin.setOnClickListener(v -> {
            if (isLocked) {
                Toast.makeText(LoginActivity.this, "Please wait for 30 seconds before trying again.", Toast.LENGTH_SHORT).show();
                return;
            }

            String email = etEmail.getText().toString().trim();
            String schoolId = etSchoolId.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(schoolId) || TextUtils.isEmpty(password)) {
                Toast.makeText(LoginActivity.this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.endsWith("@bisu.edu.ph")) {
                Toast.makeText(LoginActivity.this, "Use only your BISU email address.", Toast.LENGTH_SHORT).show();
                return;
            }

            // 🔹 Firebase login
            mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    FirebaseUser user = mAuth.getCurrentUser();

                    if (user != null) {
                        db.collection("users").document(email).get().addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                String storedSchoolId = documentSnapshot.getString("schoolId");

                                if (schoolId.equals(storedSchoolId)) {
                                    Toast.makeText(LoginActivity.this, "Login successful! Welcome back.", Toast.LENGTH_SHORT).show();
                                    loginAttempts = 3; // reset attempts
                                    Intent intent = new Intent(LoginActivity.this, homepage.class);
                                    intent.putExtra("userEmail", email);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    handleFailedAttempt("Incorrect School ID.");
                                }
                            } else {
                                handleFailedAttempt("User data not found in Firestore.");
                            }
                        }).addOnFailureListener(e -> handleFailedAttempt("Error fetching data: " + e.getMessage()));
                    }
                } else {
                    handleFailedAttempt("Incorrect password or account not found.");
                }
            });
        });

        // 🔹 FORGOT PASSWORD → goes to ForgotPassActivity
        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, forgotpass.class);
            startActivity(intent);
        });
    }

    // 🔹 Handle failed login attempts
    private void handleFailedAttempt(String message) {
        loginAttempts--;

        if (loginAttempts > 0) {
            Toast.makeText(LoginActivity.this, message + " Attempts left: " + loginAttempts, Toast.LENGTH_SHORT).show();
        } else {
            isLocked = true;
            btnLogin.setEnabled(false);
            Toast.makeText(LoginActivity.this, "Too many failed attempts. Try again in 30 seconds.", Toast.LENGTH_LONG).show();

            lockTimer = new CountDownTimer(30000, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    btnLogin.setText("Locked (" + millisUntilFinished / 1000 + "s)");
                }

                @Override
                public void onFinish() {
                    isLocked = false;
                    loginAttempts = 3;
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Log In");
                    Toast.makeText(LoginActivity.this, "You can now try again.", Toast.LENGTH_SHORT).show();
                }
            }.start();
        }
    }

    // 🔹 Auto skip login if already logged in
    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {
            Intent intent = new Intent(LoginActivity.this, homepage.class);
            startActivity(intent);
            finish();
        }
    }
}
