package com.example.vietnamesesentiment; // change to your package name

import androidx.appcompat.app.AppCompatActivity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import com.example.vietnamesesentiment.BuildConfig;

public class MainActivity extends AppCompatActivity {

    private static final String API_URL = BuildConfig.API_URL;

    private EditText editTextInput;
    private Button btnSubmit;
    private TextView tvEmoji, tvLabel, tvConfidence;
    private LinearLayout rootLayout;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editTextInput  = findViewById(R.id.editTextInput);
        btnSubmit      = findViewById(R.id.btnSubmit);
        tvEmoji        = findViewById(R.id.tvEmoji);
        tvLabel        = findViewById(R.id.tvLabel);
        tvConfidence   = findViewById(R.id.tvConfidence);
        rootLayout     = findViewById(R.id.rootLayout);
        progressBar    = findViewById(R.id.progressBar);

        btnSubmit.setOnClickListener(v -> {
            String text = editTextInput.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập văn bản!", Toast.LENGTH_SHORT).show();
                return;
            }
            analyzeText(text);
        });
    }

    private void analyzeText(String text) {
        // Show loading, disable button
        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);
        tvEmoji.setText("");
        tvLabel.setText("");
        tvConfidence.setText("");

        // Network call must be off the main thread
        new Thread(() -> {
            try {
                // Build request body
                JSONObject body = new JSONObject();
                body.put("text", text);
                byte[] postData = body.toString().getBytes(StandardCharsets.UTF_8);

                // Open connection
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData);
                }

                // Read response
                int code = conn.getResponseCode();
                InputStream is = (code == 200) ? conn.getInputStream() : conn.getErrorStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject result = new JSONObject(sb.toString());
                String label      = result.getString("label");
                double confidence = result.getDouble("confidence");

                // Update UI on main thread
                runOnUiThread(() -> updateUI(label, confidence));

            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Lỗi kết nối: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                });
            }
        }).start();
    }

    private void updateUI(String label, double confidence) {
        progressBar.setVisibility(View.GONE);
        btnSubmit.setEnabled(true);

        String emoji;
        int bgColor;

        switch (label) {
            case "POS":
                emoji   = "😀";
                bgColor = Color.parseColor("#4CAF50"); // green
                break;
            case "NEG":
                emoji   = "😢";
                bgColor = Color.parseColor("#7B1E1E"); // dark red
                break;
            default: // NEU
                emoji   = "😐";
                bgColor = Color.parseColor("#FFA000"); // amber
                break;
        }

        tvEmoji.setText(emoji);
        tvLabel.setText(label);
        tvLabel.setTextColor(Color.WHITE);
        tvConfidence.setText(String.format("Confidence: %.1f%%", confidence * 100));
        tvConfidence.setTextColor(Color.WHITE);
        rootLayout.setBackgroundColor(bgColor);
    }
}