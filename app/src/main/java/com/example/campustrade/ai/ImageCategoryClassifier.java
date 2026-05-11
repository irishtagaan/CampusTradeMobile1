package com.example.campustrade.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import java.io.IOException;

/**
 * AI Image Category Classifier for CampusTrade.
 * Uses Gemini Vision API to classify product photos
 * into campus-specific item categories.
 */
public class ImageCategoryClassifier {

    private static final String TAG = "ImageCategoryClassifier";
    private final GeminiApiClient gemini;
    private final Context context;

    public static final String[] CATEGORIES = {
            "Textbooks", "Electronics", "Uniforms",
            "School Supplies", "Lab Equipment", "Clothing",
            "Food & Snacks", "Accessories", "Sports Gear", "Others"
    };

    private static final String PROMPT =
            "You are a product classifier for a campus marketplace. " +
            "Identify the exact item in this image (e.g., 'Casio Calculator', 'Nike Shoes', 'Physics Textbook'). " +
            "Also, classify it into ONE of these categories: " +
            "Textbooks, Electronics, Uniforms, School Supplies, " +
            "Lab Equipment, Clothing, Food & Snacks, Accessories, " +
            "Sports Gear, or Others. " +
            "Reply strictly in this format: Product Name|Category";

    public interface ClassificationCallback {
        void onResult(String productName, String category, float confidence);
        void onError(String error);
    }

    public ImageCategoryClassifier(Context context) {
        this.context = context;
        this.gemini = GeminiApiClient.getInstance(context);
    }

    public void classifyImage(Uri imageUri, ClassificationCallback cb) {
        try {
            Bitmap bmp;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                android.graphics.ImageDecoder.Source source = 
                        android.graphics.ImageDecoder.createSource(context.getContentResolver(), imageUri);
                bmp = android.graphics.ImageDecoder.decodeBitmap(source);
            } else {
                bmp = MediaStore.Images.Media.getBitmap(context.getContentResolver(), imageUri);
            }
            
            // Convert to standard software bitmap
            Bitmap softwareBmp = bmp.copy(Bitmap.Config.ARGB_8888, true);
            classifyBitmap(softwareBmp, cb);
        } catch (Exception e) {
            Log.e(TAG, "Image load error", e);
            cb.onError("Image Load Error: " + e.getMessage());
        }
    }

    public void classifyBitmap(Bitmap bitmap, ClassificationCallback cb) {
        gemini.sendImagePrompt(bitmap, PROMPT,
                new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String response) {
                Log.d(TAG, "Gemini Raw: " + response);
                String[] parts = parseResult(response);
                String productName = parts[0];
                String cat = parts[1];
                cb.onResult(productName, cat, cat.equals("Others") ? 0.5f : 0.9f);
            }
            @Override
            public void onError(String error) {
                cb.onError(error); // Pass exactly what Gemini returned
            }
        });
    }

    private String[] parseResult(String resp) {
        String defaultName = "Item";
        String defaultCat = "Others";
        if (resp == null || resp.trim().isEmpty()) {
            return new String[]{defaultName, defaultCat};
        }
        
        String[] split = resp.split("\\|");
        if (split.length >= 2) {
            String name = split[0].trim().replaceAll("[\"'\n\r]", "");
            String rawCat = split[1].trim().replaceAll("[\"'\n\r]", "");
            return new String[]{name, extractValidCategory(rawCat)};
        } else {
            // Fallback if AI didn't use | separator
            return new String[]{defaultName, extractValidCategory(resp)};
        }
    }

    private String extractValidCategory(String c) {
        if (c == null) return "Others";
        c = c.trim().replaceAll("[\"'.\n\r]", "").trim();
        for (String cat : CATEGORIES) {
            if (c.equalsIgnoreCase(cat)) return cat;
        }
        String low = c.toLowerCase();
        for (String cat : CATEGORIES) {
            if (low.contains(cat.toLowerCase())) return cat;
        }
        if (low.contains("book")) return "Textbooks";
        if (low.contains("electro") || low.contains("phone")
                || low.contains("laptop")) return "Electronics";
        if (low.contains("uniform")) return "Uniforms";
        if (low.contains("suppl") || low.contains("pen")
                || low.contains("bag")) return "School Supplies";
        if (low.contains("lab")) return "Lab Equipment";
        if (low.contains("cloth") || low.contains("shirt")
                || low.contains("shoe")) return "Clothing";
        if (low.contains("food") || low.contains("snack")) return "Food & Snacks";
        if (low.contains("accessor") || low.contains("watch")) return "Accessories";
        if (low.contains("sport") || low.contains("ball")) return "Sports Gear";
        return "Others";
    }

    public static int getCategoryIndex(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equalsIgnoreCase(category)) return i;
        }
        return CATEGORIES.length - 1;
    }

    public static String getCategoryEmoji(String category) {
        if (category == null) return "📦";
        switch (category) {
            case "Textbooks": return "📚";
            case "Electronics": return "💻";
            case "Uniforms": return "👔";
            case "School Supplies": return "✏️";
            case "Lab Equipment": return "🔬";
            case "Clothing": return "👕";
            case "Food & Snacks": return "🍔";
            case "Accessories": return "💎";
            case "Sports Gear": return "⚽";
            default: return "📦";
        }
    }
}
