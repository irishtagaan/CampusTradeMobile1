package com.example.campustrade.ai;

import android.content.Context;
import android.util.Log;

import com.example.campustrade.PostModel;

import java.util.ArrayList;
import java.util.List;

/**
 * AI Semantic Search Engine for CampusTrade.
 * Uses Gemini API to understand search intent and
 * rank items by semantic relevance instead of
 * simple string matching.
 */
public class SemanticSearchEngine {

    private static final String TAG = "SemanticSearchEngine";
    private final GeminiApiClient gemini;

    public interface SearchCallback {
        void onResults(List<PostModel> ranked);
        void onError(String error);
    }

    public SemanticSearchEngine(Context context) {
        this.gemini = GeminiApiClient.getInstance(context);
    }

    /**
     * Rank items by semantic relevance to the search query.
     * Sends the query + item list to Gemini and gets ranked IDs back.
     *
     * @param query  User's search text
     * @param items  All available items to search through
     * @param callback Callback with ranked results
     */
    public void search(String query, List<PostModel> items,
                       SearchCallback callback) {
        if (items == null || items.isEmpty()) {
            callback.onResults(new ArrayList<>());
            return;
        }

        // Build item list string for Gemini
        StringBuilder itemList = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            PostModel p = items.get(i);
            itemList.append(i).append(". ")
                    .append(p.getItemName() != null ? p.getItemName() : "")
                    .append(" - ")
                    .append(p.getItemDescription() != null
                            ? p.getItemDescription() : "")
                    .append(" [₱").append(p.getItemPrice() != null
                            ? p.getItemPrice() : "0")
                    .append("]");
            if (p.getCategory() != null) {
                itemList.append(" (").append(p.getCategory()).append(")");
            }
            itemList.append("\n");
        }

        String prompt = "You are a search engine for a campus marketplace. " +
                "A student searched: \"" + query + "\"\n\n" +
                "Here are the available items:\n" +
                itemList.toString() + "\n" +
                "Return ONLY the index numbers of relevant items, " +
                "ordered by relevance (most relevant first). " +
                "Use comma-separated numbers. " +
                "If nothing matches, return \"NONE\". " +
                "Example: 2,0,5,3";

        gemini.sendTextPrompt(prompt, new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String response) {
                List<PostModel> ranked = parseRankedResults(
                        response, items);
                Log.d(TAG, "Semantic search: " + query
                        + " → " + ranked.size() + " results");
                callback.onResults(ranked);
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Semantic search failed: " + error);
                callback.onError(error);
            }
        });
    }

    /**
     * Parse Gemini's comma-separated index response into
     * an ordered list of PostModels.
     */
    private List<PostModel> parseRankedResults(String response,
                                                List<PostModel> items) {
        List<PostModel> ranked = new ArrayList<>();

        if (response == null || response.trim().equalsIgnoreCase("NONE")) {
            return ranked;
        }

        String cleaned = response.trim()
                .replaceAll("[^0-9,]", "");

        if (cleaned.isEmpty()) return ranked;

        String[] parts = cleaned.split(",");
        for (String part : parts) {
            try {
                int idx = Integer.parseInt(part.trim());
                if (idx >= 0 && idx < items.size()) {
                    PostModel item = items.get(idx);
                    if (!ranked.contains(item)) {
                        ranked.add(item);
                    }
                }
            } catch (NumberFormatException ignored) {}
        }

        return ranked;
    }
}
