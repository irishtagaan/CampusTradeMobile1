package com.example.campustrade;

public class UserChat {
    private String uid;
    private String name;
    private String profileImageUrl;
    private String email;
    private String lastMessage; // ✅ Added lastMessage field

    // 🔹 Empty constructor (required by Firestore)
    public UserChat() {}

    // 🔹 Constructor without lastMessage (optional)
    public UserChat(String uid, String name, String profileImageUrl, String email) {
        this.uid = uid;
        this.name = name;
        this.profileImageUrl = profileImageUrl;
        this.email = email;
        this.lastMessage = "";
    }

    // 🔹 Full constructor with lastMessage
    public UserChat(String uid, String name, String profileImageUrl, String email, String lastMessage) {
        this.uid = uid;
        this.name = name;
        this.profileImageUrl = profileImageUrl;
        this.email = email;
        this.lastMessage = lastMessage;
    }

    // 🔹 Getters
    public String getUid() {
        return uid;
    }

    public String getName() {
        return name;
    }

    public String getProfileImageUrl() {  // ✅ fixed getter name
        return profileImageUrl;
    }

    public String getEmail() {
        return email;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    // 🔹 Optional: Setter for lastMessage (useful if you want to update later)
    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }
}
