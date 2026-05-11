package com.example.campustrade.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 🧠 Central Gemini API Client for CampusTrade
 *
 * Handles all communication with Google's Gemini REST API.
 * Used by ImageCategoryClassifier, PriceSuggestionEngine,
 * and SemanticSearchEngine.
 *
 * Model: gemini-2.5-flash-lite
 */
public class GeminiApiClient {

    private static final String TAG = "GeminiApiClient";
    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final String apiKey;
    private final ExecutorService executor;

    // Singleton instance
    private static GeminiApiClient instance;

    /**
     * Get the singleton instance. Call initialize() first.
     */
    public static synchronized GeminiApiClient getInstance(Context context) {
        if (instance == null) {
            String key = com.example.campustrade.BuildConfig.GEMINI_API_KEY;
            instance = new GeminiApiClient(key);
        }
        return instance;
    }

    /**
     * Create with explicit API key.
     */
    public static synchronized GeminiApiClient getInstance(String apiKey) {
        if (instance == null) {
            instance = new GeminiApiClient(apiKey);
        }
        return instance;
    }

    private GeminiApiClient(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
        this.executor = Executors.newFixedThreadPool(3);
    }

    // ═══════════════════════════════════════════════════════
    // Callback Interfaces
    // ═══════════════════════════════════════════════════════

    public interface GeminiCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    // ═══════════════════════════════════════════════════════
    // TEXT-ONLY Request
    // ═══════════════════════════════════════════════════════

    /**
     * Send a text-only prompt to Gemini.
     *
     * @param prompt   The text prompt
     * @param callback Callback with the response text
     */
    public void sendTextPrompt(String prompt, GeminiCallback callback) {
        executor.execute(() -> {
            try {
                // Build request body
                JsonObject requestBody = buildTextRequest(prompt);
                String responseText = executeRequest(requestBody);
                callback.onSuccess(responseText);
            } catch (Exception e) {
                Log.e(TAG, "Text prompt failed: " + e.getMessage());
                callback.onError(e.getMessage());
            }
        });
    }

    // ═══════════════════════════════════════════════════════
    // IMAGE + TEXT Request (Vision)
    // ═══════════════════════════════════════════════════════

    /**
     * Send an image + text prompt to Gemini (multimodal).
     *
     * @param bitmap   The image to analyze
     * @param prompt   The text prompt alongside the image
     * @param callback Callback with the response text
     */
    public void sendImagePrompt(Bitmap bitmap, String prompt, GeminiCallback callback) {
        executor.execute(() -> {
            try {
                // Convert bitmap to base64
                String base64Image = bitmapToBase64(bitmap);

                // Build multimodal request body
                JsonObject requestBody = buildImageRequest(base64Image, prompt);
                String responseText = executeRequest(requestBody);
                callback.onSuccess(responseText);
            } catch (Exception e) {
                Log.e(TAG, "Image prompt failed: " + e.getMessage());
                callback.onError(e.getMessage());
            }
        });
    }

    // ═══════════════════════════════════════════════════════
    // Internal: Build JSON Request Bodies
    // ═══════════════════════════════════════════════════════

    /**
     * Build a text-only Gemini API request body.
     */
    private JsonObject buildTextRequest(String prompt) {
        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);

        JsonArray parts = new JsonArray();
        parts.add(textPart);

        JsonObject content = new JsonObject();
        content.addProperty("role", "user");
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject body = new JsonObject();
        body.add("contents", contents);

        // Add generation config for consistent output
        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("temperature", 0.2);
        genConfig.addProperty("maxOutputTokens", 500);
        body.add("generationConfig", genConfig);

        return body;
    }

    /**
     * Build an image + text multimodal Gemini API request body.
     */
    private JsonObject buildImageRequest(String base64Image, String prompt) {
        // Image part
        JsonObject inlineData = new JsonObject();
        inlineData.addProperty("mimeType", "image/jpeg");
        inlineData.addProperty("data", base64Image);

        JsonObject imagePart = new JsonObject();
        imagePart.add("inlineData", inlineData);

        // Text part
        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);

        // Combine parts
        JsonArray parts = new JsonArray();
        parts.add(imagePart);
        parts.add(textPart);

        JsonObject content = new JsonObject();
        content.addProperty("role", "user");
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject body = new JsonObject();
        body.add("contents", contents);

        // Add generation config
        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("temperature", 0.1);
        genConfig.addProperty("maxOutputTokens", 300);
        body.add("generationConfig", genConfig);

        return body;
    }

    // ═══════════════════════════════════════════════════════
    // Internal: Execute HTTP Request
    // ═══════════════════════════════════════════════════════

    /**
     * Execute the API request and extract the response text.
     */
    private String executeRequest(JsonObject requestBody) throws IOException {
        String url = BASE_URL + "?key=" + apiKey;

        RequestBody body = RequestBody.create(gson.toJson(requestBody), JSON);
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                Log.e(TAG, "API Error " + response.code() + ": " + errorBody);
                throw new IOException("Gemini API error " + response.code() + ": " + errorBody);
            }

            String responseBody = response.body().string();
            return extractTextFromResponse(responseBody);
        }
    }

    /**
     * Extract the text content from a Gemini API JSON response.
     */
    private String extractTextFromResponse(String jsonResponse) {
        try {
            JsonObject root = gson.fromJson(jsonResponse, JsonObject.class);
            JsonArray candidates = root.getAsJsonArray("candidates");

            if (candidates != null && candidates.size() > 0) {
                JsonObject firstCandidate = candidates.get(0).getAsJsonObject();
                JsonObject content = firstCandidate.getAsJsonObject("content");
                JsonArray parts = content.getAsJsonArray("parts");

                if (parts != null && parts.size() > 0) {
                    return parts.get(0).getAsJsonObject().get("text").getAsString().trim();
                }
            }

            return "No response generated";
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse response: " + e.getMessage());
            return "Error parsing response";
        }
    }

    // ═══════════════════════════════════════════════════════
    // Utility: Bitmap to Base64
    // ═══════════════════════════════════════════════════════

    /**
     * Convert a Bitmap to a base64 string.
     * Resizes to max 512px to reduce API payload size.
     */
    private String bitmapToBase64(Bitmap bitmap) {
        // Resize to reduce payload (max 512px on longest side)
        Bitmap resized = resizeBitmap(bitmap, 512);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 85, baos);
        byte[] imageBytes = baos.toByteArray();

        return Base64.encodeToString(imageBytes, Base64.NO_WRAP);
    }

    /**
     * Resize bitmap to fit within maxSize while preserving aspect ratio.
     */
    private Bitmap resizeBitmap(Bitmap original, int maxSize) {
        int width = original.getWidth();
        int height = original.getHeight();

        if (width <= maxSize && height <= maxSize) {
            return original;
        }

        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);

        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
}
