package com.example.campustrade.ai;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AI Price Suggestion Engine for CampusTrade.
 * Combines Firestore historical data with Gemini AI
 * to suggest fair pricing for items.
 */
public class PriceSuggestionEngine {

    private static final String TAG = "PriceSuggestionEngine";
    private final FirebaseFirestore db;
    private final GeminiApiClient gemini;

    public static class PriceSuggestion {
        public final double minPrice;
        public final double maxPrice;
        public final double medianPrice;
        public final double meanPrice;
        public final int sampleCount;
        public final String category;
        public final boolean hasData;
        public String aiInsight;

        public PriceSuggestion(double min, double max, double median,
                               double mean, int count, String cat) {
            this.minPrice = min;
            this.maxPrice = max;
            this.medianPrice = median;
            this.meanPrice = mean;
            this.sampleCount = count;
            this.category = cat;
            this.hasData = count >= 2;
            this.aiInsight = "";
        }

        public String getDisplayText() {
            if (!hasData) return "Not enough data for price suggestion.";
            return String.format("Similar items: ₱%.0f – ₱%.0f (avg ₱%.0f)",
                    minPrice, maxPrice, meanPrice);
        }

        public String assessPrice(double price) {
            if (!hasData) return "";
            if (price < minPrice * 0.5) return "⚠️ Seems too low";
            if (price < minPrice) return "💚 Great deal!";
            if (price <= maxPrice) return "✅ Fair price";
            if (price <= maxPrice * 1.5) return "🔶 Above average";
            return "🔴 Seems high";
        }
    }

    public interface PriceSuggestionCallback {
        void onResult(PriceSuggestion suggestion);
        void onError(String error);
    }

    public PriceSuggestionEngine(Context context) {
        this.db = FirebaseFirestore.getInstance();
        this.gemini = GeminiApiClient.getInstance(context);
    }

    /**
     * Get price suggestion using ONLY Gemini AI (world market base).
     */
    public void getSuggestion(String category, String itemName,
                              PriceSuggestionCallback callback) {
        
        String prompt = buildPricePrompt(itemName, category);
        
        gemini.sendTextPrompt(prompt, new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String resp) {
                // Since we no longer use local stats, we create an empty suggestion
                // and rely solely on the AI insight string to show the price.
                PriceSuggestion stat = new PriceSuggestion(0, 0, 0, 0, 0, category);
                stat.aiInsight = resp.trim();
                callback.onResult(stat);
            }
            
            @Override
            public void onError(String err) {
                callback.onError("Could not get price data");
            }
        });
    }

    private String buildPricePrompt(String itemName, String category) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a pricing advisor for a campus marketplace. ");
        sb.append("A student wants to sell: \"").append(itemName);
        sb.append("\" (category: ").append(category).append("). ");
        sb.append("Based on global real-world market prices for second-hand items, ");
        sb.append("provide a highly realistic estimated price range in Philippine Pesos (₱). ");
        sb.append("Also include a 1-sentence tip in Filipino/English. ");
        sb.append("Keep it short and friendly. Max 25 words.");
        return sb.toString();
    }

    private PriceSuggestion calcStats(List<Double> prices, String cat) {
        if (prices.isEmpty()) {
            return new PriceSuggestion(0, 0, 0, 0, 0, cat);
        }
        Collections.sort(prices);
        int n = prices.size();
        double sum = 0;
        for (double p : prices) sum += p;
        double mean = sum / n;
        double median = n % 2 == 0
                ? (prices.get(n/2 - 1) + prices.get(n/2)) / 2.0
                : prices.get(n/2);
        double p25 = percentile(prices, 25);
        double p75 = percentile(prices, 75);
        return new PriceSuggestion(p25, p75, median, mean, n, cat);
    }

    private double percentile(List<Double> sorted, int pct) {
        if (sorted.size() == 1) return sorted.get(0);
        double idx = (pct / 100.0) * (sorted.size() - 1);
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        if (lo == hi) return sorted.get(lo);
        double frac = idx - lo;
        return sorted.get(lo) + frac * (sorted.get(hi) - sorted.get(lo));
    }
}
