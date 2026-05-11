package com.example.campustrade;

public class PostModel {
    private String id;
    private String itemName;
    private String itemPrice;
    private String itemDescription;
    private String imageUrl;
    private String postedBy;
    private String sellerUid;
    private boolean isSold;
    private long timestamp;
    private int searchScore; // ✅ for AI search ranking
    private String category; // ✅ AI auto-categorized
    private double categoryConfidence; // ✅ AI confidence score

    public PostModel() {}

    // Getters & setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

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

    public String getSellerUid() { return sellerUid; }
    public void setSellerUid(String sellerUid) { this.sellerUid = sellerUid; }

    public boolean isSold() { return isSold; }
    public void setSold(boolean sold) { isSold = sold; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getSearchScore() { return searchScore; }
    public void setSearchScore(int searchScore) { this.searchScore = searchScore; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getCategoryConfidence() { return categoryConfidence; }
    public void setCategoryConfidence(double categoryConfidence) { this.categoryConfidence = categoryConfidence; }
}
