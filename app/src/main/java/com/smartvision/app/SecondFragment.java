package com.smartvision.app;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.smartvision.app.databinding.FragmentSecondBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SecondFragment extends Fragment {

    private FragmentSecondBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentSecondBinding.inflate(inflater, container, false);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        binding.buttonSecond.setOnClickListener(v ->
                NavHostFragment.findNavController(SecondFragment.this)
                        .navigate(R.id.action_SecondFragment_to_FirstFragment)
        );

        loadReports();
    }

    private void loadReports() {

        if (auth.getCurrentUser() == null) {
            binding.textHistoryInfo.setText("Please login to view your reports.");
            binding.textHistoryEmpty.setVisibility(View.VISIBLE);
            binding.textHistoryEmpty.setText("No logged-in user found.");
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        binding.historyProgress.setVisibility(View.VISIBLE);
        binding.textHistoryEmpty.setVisibility(View.GONE);
        binding.historyContainer.removeAllViews();

        db.collection("reports")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (binding == null) return;

                    binding.historyProgress.setVisibility(View.GONE);

                    if (querySnapshot.isEmpty()) {
                        binding.textHistoryEmpty.setVisibility(View.VISIBLE);
                        binding.textHistoryEmpty.setText("No reports submitted yet.");
                        return;
                    }

                    binding.textHistoryInfo.setText(
                            "Total Reports: " + querySnapshot.size()
                    );

                    for (QueryDocumentSnapshot document : querySnapshot) {

                        String issueType = document.getString("issueType");
                        String severity = document.getString("severity");
                        String status = document.getString("status");
                        String dateTime = document.getString("dateTime");

                        Double confidence = document.getDouble("confidence");

                        if (issueType == null) issueType = "Unknown Issue";
                        if (severity == null) severity = "Unknown";
                        if (status == null) status = "Pending";
                        if (dateTime == null) dateTime = "Date unavailable";

                        String confidenceText = confidence == null
                                ? "Unavailable"
                                : String.format(Locale.getDefault(), "%.2f%%", confidence);

                        addReportCard(
                                issueType,
                                severity,
                                confidenceText,
                                dateTime,
                                status
                        );
                    }
                })
                .addOnFailureListener(e -> {

                    if (binding == null) return;

                    binding.historyProgress.setVisibility(View.GONE);
                    binding.textHistoryEmpty.setVisibility(View.VISIBLE);
                    binding.textHistoryEmpty.setText(
                            "Unable to load reports.\n" + e.getMessage()
                    );
                });
    }

    private void addReportCard(
            String issueType,
            String severity,
            String confidence,
            String dateTime,
            String status
    ) {

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 20, 20, 20);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 16);
        card.setLayoutParams(cardParams);
        card.setBackgroundColor(Color.rgb(235, 243, 255));

        addText(card, "Issue: " + issueType, 20, true);
        addText(card, "Severity: " + severity, 16, false);
        addText(card, "Confidence: " + confidence, 16, false);
        addText(card, "Date & Time: " + dateTime, 14, false);
        addText(card, "Status: " + status, 16, true);

        binding.historyContainer.addView(card);
    }

    private void addText(
            LinearLayout container,
            String text,
            int size,
            boolean bold
    ) {

        TextView textView = new TextView(requireContext());

        textView.setText(text);
        textView.setTextSize(size);
        textView.setTextColor(Color.BLACK);

        if (bold) {
            textView.setTypeface(null, android.graphics.Typeface.BOLD);
        }

        textView.setPadding(0, 6, 0, 6);

        container.addView(textView);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
