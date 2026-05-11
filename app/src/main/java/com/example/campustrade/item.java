package com.example.campustrade;

public class item {
    private String name;
    private String price;
    private boolean isSold;
    private String imageUrl;  // 🔹 Changed from int imageResId → String imageUrl (for Firebase images)
    private String userId;    // 🔹 To identify which user posted the item
    private String itemId;    // 🔹 Firestore document ID

    // 🔹 Empty constructor required for Firestore
    public item() {
    }

    // 🔹 Full constructor
    public item(String name, String price, boolean isSold, String imageUrl, String userId, String itemId) {
        this.name = name;
        this.price = price;
        this.isSold = isSold;
        this.imageUrl = imageUrl;
        this.userId = userId;
        this.itemId = itemId;
    }

    // 🔹 Getters
    public String getName() {
        return name;
    }

    public String getPrice() {
        return price;
    }

    public boolean isSold() {
        return isSold;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getUserId() {
        return userId;
    }

    public String getItemId() {
        return itemId;
    }

    // 🔹 Setters (Firestore sometimes needs these)
    public void setName(String name) {
        this.name = name;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public void setSold(boolean sold) {
        isSold = sold;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }
}
