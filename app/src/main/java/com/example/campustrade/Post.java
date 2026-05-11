package com.example.campustrade;

public class Post {
    private String itemId;
    private String itemName;
    private String itemPrice;
    private String itemDescription;
    private String imageUrl;
    private String postedBy;
    private boolean isSold;

    public Post() {} // Required empty constructor for Firestore

    // Getters & Setters
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getItemPrice() { return itemPrice; }
    public void setItemPrice(String itemPrice) { this.itemPrice = itemPrice; }

    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getPostedBy() { return postedBy; }
    public void setPostedBy(String postedBy) { this.postedBy = postedBy; }

    public boolean isSold() { return isSold; }
    public void setSold(boolean sold) { isSold = sold; }
}
