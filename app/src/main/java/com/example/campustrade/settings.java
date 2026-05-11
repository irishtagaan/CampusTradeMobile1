package com.example.campustrade;


import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public class settings extends AppCompatActivity {

    private TextView btnChangePassword, btnEditProfile, btnLogout;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);

        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnLogout = findViewById(R.id.btnLogout);
        mAuth = FirebaseAuth.getInstance();

        // 🟣 Change Password
        btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(settings.this, changepass.class);
            startActivity(intent);
        });

        // 🟣 Edit Profile
        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(settings.this, EditProfile.class);
            startActivity(intent);
        });

        // 🔴 Logout Confirmation
        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(settings.this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to log out?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        mAuth.signOut();
                        Intent intent = new Intent(settings.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
}

