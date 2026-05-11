package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashMap;

public class forgotpass extends AppCompatActivity {

    private EditText etEmailForgot;
    private Button btnResetPassword, btnBack;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgotpass);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmailForgot = findViewById(R.id.etEmailForgot);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        btnBack = findViewById(R.id.btnBack);

        // 🔹 Reset Password Button
        btnResetPassword.setOnClickListener(v -> {
            String email = etEmailForgot.getText().toString().trim();

            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your BISU email.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.endsWith("@bisu.edu.ph")) {
                Toast.makeText(this, "Use your BISU email address only.", Toast.LENGTH_SHORT).show();
                return;
            }

            // ✅ Send Firebase reset email
            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this,
                                    "Password reset link sent to " + email,
                                    Toast.LENGTH_LONG).show();

                            // ✅ Save a system-level log (optional)
                            saveResetNotification(email);

                            // Go back to Login
                            Intent intent = new Intent(this, LoginActivity.class);
                            startActivity(intent);
                            finish();

                        } else {
                            Exception e = task.getException();
                            if (e instanceof FirebaseAuthInvalidUserException) {
                                Toast.makeText(this,
                                        "No account found with that email. Please register first.",
                                        Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(this,
                                        "Failed to send reset email: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                                Log.e("ForgotPass", "Error sending reset email", e);
                            }
                        }
                    });
        });

        // 🔹 Back Button
        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    // ✅ Always log in Firestore for reference — even without user session
    private void saveResetNotification(String email) {
        HashMap<String, Object> data = new HashMap<>();
        data.put("email", email);
        data.put("title", "Password Reset Requested");
        data.put("body", "A password reset link was requested for " + email +
                " on " + DateFormat.getDateInstance().format(new Date()));
        data.put("type", "passwordReset");
        data.put("read", false);
        data.put("timestamp", System.currentTimeMillis());

        db.collection("notifications").add(data)
                .addOnSuccessListener(doc -> Log.d("ForgotPass", "Reset notification saved."))
                .addOnFailureListener(e -> Log.e("ForgotPass", "Error saving reset notification", e));
    }
}
