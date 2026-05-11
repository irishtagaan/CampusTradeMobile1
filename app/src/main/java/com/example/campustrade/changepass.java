package com.example.campustrade;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class changepass extends AppCompatActivity {

    EditText etCurrentPassword, etNewPassword, etConfirmPassword;
    Button btnSavePassword;

    FirebaseAuth mAuth;
    FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.changepassactivity);

        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnSavePassword = findViewById(R.id.btnSavePassword);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        btnSavePassword.setOnClickListener(v -> updatePassword());
    }

    private void updatePassword() {
        String current = etCurrentPassword.getText().toString().trim();
        String newPass = etNewPassword.getText().toString().trim();
        String confirm = etConfirmPassword.getText().toString().trim();

        if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newPass.equals(confirm)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentUser == null || currentUser.getEmail() == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ Reauthenticate before changing password
        currentUser.reauthenticate(
                EmailAuthProvider.getCredential(currentUser.getEmail(), current)
        ).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // ✅ Update password
                currentUser.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                    if (updateTask.isSuccessful()) {

                        // 🔥 Create Firestore notification when password changes
                        FirebaseFirestore db = FirebaseFirestore.getInstance();
                        Map<String, Object> notification = new HashMap<>();
                        notification.put("userId", currentUser.getUid());
                        notification.put("title", "Password Changed");
                        notification.put("body", "Your account password was updated successfully.");
                        notification.put("type", "passwordChange");
                        notification.put("read", false);
                        notification.put("timestamp", FieldValue.serverTimestamp());

                        db.collection("notifications")
                                .add(notification)
                                .addOnSuccessListener(documentReference -> {
                                    Toast.makeText(changepass.this, "🔐 Password successfully changed!", Toast.LENGTH_SHORT).show();
                                    // Delay a bit before closing to ensure smooth UI
                                    etCurrentPassword.postDelayed(() -> finish(), 700);
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(changepass.this, "Password changed, but failed to log notification: " + e.getMessage(), Toast.LENGTH_LONG).show()
                                );

                    } else {
                        Toast.makeText(changepass.this, "Failed to update password: " + updateTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                Toast.makeText(this, "Current password is incorrect.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
