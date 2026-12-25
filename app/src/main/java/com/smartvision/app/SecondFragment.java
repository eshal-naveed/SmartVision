package com.smartvision.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.smartvision.app.databinding.FragmentSecondBinding;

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

                        String reportId = document.getId();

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
                                : String.format(
                                Locale.getDefault(),
                                "%.2f%%",
                                confidence
                        );

                        addReportCard(
                                reportId,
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
            String reportId,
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

        TextView statusText = addText(
                card,
                "Status: " + status,
                16,
                true
        );

        Button updateButton = new Button(requireContext());
        updateButton.setText("Update Status");
        updateButton.setAllCaps(false);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        buttonParams.topMargin = 12;
        updateButton.setLayoutParams(buttonParams);

        updateButton.setOnClickListener(v ->
                showStatusDialog(reportId, statusText, updateButton)
        );

        card.addView(updateButton);

        binding.historyContainer.addView(card);
    }

    private void showStatusDialog(
            String reportId,
            TextView statusText,
            Button updateButton
    ) {

        String[] statuses = {
                "Pending",
                "In Progress",
                "Resolved"
        };

        new AlertDialog.Builder(requireContext())
                .setTitle("Update Report Status")
                .setItems(statuses, (dialog, which) -> {

                    String selectedStatus = statuses[which];

                    updateReportStatus(
                            reportId,
                            selectedStatus,
                            statusText,
                            updateButton
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateReportStatus(
            String reportId,
            String newStatus,
            TextView statusText,
            Button updateButton
    ) {

        updateButton.setEnabled(false);
        updateButton.setText("Updating...");

        db.collection("reports")
                .document(reportId)
                .update("status", newStatus)
                .addOnSuccessListener(unused -> {

                    if (binding == null) return;

                    statusText.setText("Status: " + newStatus);

                    updateButton.setEnabled(true);
                    updateButton.setText("Update Status");

                    Toast.makeText(
                            requireContext(),
                            "Status updated to " + newStatus,
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(e -> {

                    if (binding == null) return;

                    updateButton.setEnabled(true);
                    updateButton.setText("Update Status");

                    Toast.makeText(
                            requireContext(),
                            "Status update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private TextView addText(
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
            textView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        textView.setPadding(0, 6, 0, 6);

        container.addView(textView);

        return textView;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
