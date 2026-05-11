package com.example.campustrade;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class messages extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private MessagesAdapter adapter;
    private List<UserChat> chatList;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messages);

        recyclerView = findViewById(R.id.recyclerViewMessages);
        progressBar = findViewById(R.id.progressBarMessages);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatList = new ArrayList<>();
        adapter = new MessagesAdapter(chatList, this::openChat);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadChats();
    }

    private void loadChats() {
        progressBar.setVisibility(View.VISIBLE);
        String userEmail = currentUser.getEmail(); // ✅ Your Firestore uses emails, not UIDs

        db.collection("messages")
                .whereArrayContains("participants", userEmail)
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Set<String> uniqueUserEmails = new HashSet<>();
                        Map<String, String> lastMessages = new HashMap<>();

                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            List<String> participants = (List<String>) doc.get("participants");
                            String lastMessage = doc.getString("lastMessage");

                            if (participants != null) {
                                for (String participant : participants) {
                                    if (!participant.equals(userEmail)) {
                                        uniqueUserEmails.add(participant);
                                        if (lastMessage != null) {
                                            lastMessages.put(participant, lastMessage);
                                        }
                                    }
                                }
                            }
                        }

                        fetchUserDetails(uniqueUserEmails, lastMessages);
                    } else {
                        Toast.makeText(this, "Failed to load chats.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void fetchUserDetails(Set<String> userEmails, Map<String, String> lastMessages) {
        chatList.clear();
        if (userEmails.isEmpty()) {
            adapter.notifyDataSetChanged();
            return;
        }

        for (String email : userEmails) {
            db.collection("users")
                    .whereEqualTo("email", email)
                    .get()
                    .addOnSuccessListener(query -> {
                        if (!query.isEmpty()) {
                            DocumentSnapshot doc = query.getDocuments().get(0);

                            String uid = doc.getId();
                            String name = doc.getString("fullName");

                            // ✅ FIXED: use correct Firestore field name
                            String profileImageUrl = doc.getString("profileImageUrl");

                            String lastMessage = lastMessages.getOrDefault(email, "");

                            chatList.add(new UserChat(uid, name, profileImageUrl, email, lastMessage));
                            adapter.notifyItemInserted(chatList.size() - 1);
                        }
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error loading user: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        }
    }

    private void openChat(UserChat user) {
        Intent intent = new Intent(messages.this, chattransactions.class);
        intent.putExtra("sellerEmail", user.getEmail());
        intent.putExtra("sellerName", user.getName());
        startActivity(intent);
    }
}
