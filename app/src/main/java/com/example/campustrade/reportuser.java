package com.example.campustrade;



import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.DateFormat;
import java.util.*;

public class reportuser extends AppCompatActivity {

    private Spinner reasonSpinner;
    private EditText etDescription;
    private Button btnSubmitReport;
    private String sellerId, productName;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        reasonSpinner = findViewById(R.id.reasonSpinner);
        etDescription = findViewById(R.id.etDescription);
        btnSubmitReport = findViewById(R.id.btnSubmitReport);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Get data from previous page
        sellerId = getIntent().getStringExtra("sellerId");
        productName = getIntent().getStringExtra("productName");

        // Populate reason dropdown
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Fake item", "Overpriced item", "Scam", "Wrong item info", "Other"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        reasonSpinner.setAdapter(adapter);

        btnSubmitReport.setOnClickListener(v -> submitReport());
    }

    private void submitReport() {
        String reason = reasonSpinner.getSelectedItem().toString();
        String description = etDescription.getText().toString().trim();

        if (description.isEmpty()) {
            Toast.makeText(this, "Please describe the issue.", Toast.LENGTH_SHORT).show();
            return;
        }

        String reporterId = auth.getCurrentUser().getUid();
        Map<String, Object> report = new HashMap<>();
        report.put("product", productName);
        report.put("reason", reason);
        report.put("details", description);
        report.put("reporterId", reporterId);
        report.put("violatorId", sellerId);
        report.put("status", "Pending Review");
        report.put("date", DateFormat.getDateInstance().format(new Date()));

        db.collection("reports").add(report)
                .addOnSuccessListener(docRef -> {
                    Toast.makeText(this, "Report submitted successfully!", Toast.LENGTH_SHORT).show();

                    // 🔔 Notify admin
                    db.collection("notifications").add(new HashMap<String, Object>() {{
                        put("title", "New Report Filed");
                        put("body", "A report was submitted for product: " + productName);
                        put("type", "report");
                        put("timestamp", System.currentTimeMillis());
                        put("read", false);
                    }});

                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error submitting report.", Toast.LENGTH_SHORT).show());
    }
}
