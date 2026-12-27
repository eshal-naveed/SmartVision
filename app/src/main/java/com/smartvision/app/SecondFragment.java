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
import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import com.smartvision.app.databinding.FragmentSecondBinding;

import java.io.File;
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
                        binding.textHistoryInfo.setText("Total Reports: 0");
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
                        String dateTime = "Date unavailable";

                        Timestamp timestamp = document.getTimestamp("createdAt");

                        if (timestamp != null) {

                            SimpleDateFormat dateFormat = new SimpleDateFormat(
                                    "yyyy-MM-dd HH:mm:ss",
                                    Locale.US
                            );

                            dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));

                            dateTime = dateFormat.format(timestamp.toDate());

                        } else {

                            String oldDateTime = document.getString("dateTime");

                            if (oldDateTime != null) {
                                dateTime = oldDateTime;
                            }
                        }

                        Double confidence = document.getDouble("confidence");

                        if (issueType == null) issueType = "Unknown Issue";
                        if (severity == null) severity = "Unknown";
                        if (status == null) status = "Pending";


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

        // Delete Report Button
        Button deleteButton = new Button(requireContext());
        deleteButton.setText("Delete Report");
        deleteButton.setAllCaps(false);
        deleteButton.setTextColor(Color.RED);

        LinearLayout.LayoutParams deleteParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        deleteParams.topMargin = 8;
        deleteButton.setLayoutParams(deleteParams);

        deleteButton.setOnClickListener(v ->
                showDeleteConfirmation(reportId, deleteButton)
        );

        card.addView(deleteButton);

        binding.historyContainer.addView(card);
    }

    private void showDeleteConfirmation(
            String reportId,
            Button deleteButton
    ) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Report")
                .setMessage(
                        "Are you sure you want to delete this report?\n\n" +
                                "This action cannot be undone."
                )
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteReport(reportId, deleteButton)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteReport(
            String reportId,
            Button deleteButton
    ) {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    requireContext(),
                    "Please login first.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String currentUserId = auth.getCurrentUser().getUid();

        deleteButton.setEnabled(false);
        deleteButton.setText("Deleting...");

        db.collection("reports")
                .document(reportId)
                .get()
                .addOnSuccessListener(document -> {

                    if (binding == null) return;

                    if (!document.exists()) {
                        Toast.makeText(
                                requireContext(),
                                "Report not found.",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadReports();
                        return;
                    }

                    String reportUserId = document.getString("userId");

                    // Ensure only the logged-in user's report is deleted
                    if (reportUserId == null ||
                            !reportUserId.equals(currentUserId)) {

                        Toast.makeText(
                                requireContext(),
                                "You are not allowed to delete this report.",
                                Toast.LENGTH_LONG
                        ).show();

                        loadReports();
                        return;
                    }

                    String imageLocalPath =
                            document.getString("imageLocalPath");

                    // Delete report from Firestore
                    db.collection("reports")
                            .document(reportId)
                            .delete()
                            .addOnSuccessListener(unused -> {

                                if (binding == null) return;

                                boolean localImageDeleted = true;

                                // Delete local image if path exists
                                if (imageLocalPath != null &&
                                        !imageLocalPath.trim().isEmpty()) {

                                    try {
                                        File imageFile = new File(imageLocalPath);

                                        if (imageFile.exists()) {
                                            localImageDeleted = imageFile.delete();
                                        }

                                    } catch (Exception e) {
                                        localImageDeleted = false;
                                    }
                                }

                                Toast.makeText(
                                        requireContext(),
                                        localImageDeleted
                                                ? "Report deleted successfully."
                                                : "Report deleted. Local image could not be removed.",
                                        Toast.LENGTH_LONG
                                ).show();

                                // Reload History and update total count
                                loadReports();
                            })
                            .addOnFailureListener(e -> {

                                if (binding == null) return;

                                deleteButton.setEnabled(true);
                                deleteButton.setText("Delete Report");

                                Toast.makeText(
                                        requireContext(),
                                        "Delete failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                })
                .addOnFailureListener(e -> {

                    if (binding == null) return;

                    deleteButton.setEnabled(true);
                    deleteButton.setText("Delete Report");

                    Toast.makeText(
                            requireContext(),
                            "Unable to verify report ownership: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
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
