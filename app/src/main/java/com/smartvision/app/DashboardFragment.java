package com.smartvision.app;

import com.google.firebase.auth.FirebaseAuth;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.smartvision.app.databinding.FragmentDashboardBinding;

import java.util.HashMap;
import java.util.Map;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        binding = FragmentDashboardBinding.inflate(
                inflater, container, false);

        db = FirebaseFirestore.getInstance();

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        binding.btnDashboardAI.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_DashboardFragment_to_FirstFragment));

        binding.btnDashboardHistory.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_DashboardFragment_to_SecondFragment));

        loadDashboardData();
    }

    private void loadDashboardData() {
        db.collection("reports")
                .whereEqualTo(
                        "userId",
                        FirebaseAuth.getInstance().getCurrentUser().getUid()
                )
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (binding == null) return;

                    int total = 0;
                    int pending = 0;
                    int inProgress = 0;
                    int resolved = 0;

                    Map<String, Integer> issueCounts = new HashMap<>();

                    for (QueryDocumentSnapshot document : querySnapshot) {

                        total++;

                        String status = document.getString("status");
                        String issueType = document.getString("issueType");

                        if (status != null) {
                            if (status.equalsIgnoreCase("Pending")) {
                                pending++;
                            } else if (status.equalsIgnoreCase("In Progress")) {
                                inProgress++;
                            } else if (status.equalsIgnoreCase("Resolved")) {
                                resolved++;
                            }
                        }

                        if (issueType != null) {
                            issueCounts.put(
                                    issueType,
                                    issueCounts.getOrDefault(issueType, 0) + 1
                            );
                        }
                    }

                    String mostCommon = "No reports yet";
                    int maxCount = 0;

                    for (Map.Entry<String, Integer> entry : issueCounts.entrySet()) {
                        if (entry.getValue() > maxCount) {
                            maxCount = entry.getValue();
                            mostCommon = entry.getKey();
                        }
                    }

                    binding.txtTotalReports.setText(
                            "Total Reports: " + total);

                    binding.txtPendingReports.setText(
                            "Pending: " + pending);

                    binding.txtInProgressReports.setText(
                            "In Progress: " + inProgress);

                    binding.txtResolvedReports.setText(
                            "Resolved: " + resolved);

                    binding.txtMostCommonIssue.setText(
                            "Most Common Issue: " + mostCommon);
                })
                .addOnFailureListener(e -> {

                    if (binding != null) {
                        binding.txtTotalReports.setText(
                                "Unable to load reports");

                        binding.txtMostCommonIssue.setText(
                                "Error: " + e.getMessage());
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
