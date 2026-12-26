package com.smartvision.app;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import com.smartvision.app.databinding.FragmentDashboardBinding;

import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.formatter.PercentFormatter;

import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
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

        binding.dashboardRetryButton.setOnClickListener(v ->
                loadDashboardData());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private boolean isInternetAvailable() {

        Context context = getContext();

        if (context == null) {
            return false;
        }

        ConnectivityManager connectivityManager =
                (ConnectivityManager) context.getSystemService(
                        Context.CONNECTIVITY_SERVICE);

        if (connectivityManager == null) {
            return false;
        }

        Network network = connectivityManager.getActiveNetwork();

        if (network == null) {
            return false;
        }

        NetworkCapabilities capabilities =
                connectivityManager.getNetworkCapabilities(network);

        return capabilities != null
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private void showOfflineMessage() {

        if (binding == null) return;

        binding.dashboardProgressBar.setVisibility(View.GONE);

        binding.dashboardRetryButton.setVisibility(View.VISIBLE);

        binding.txtMostCommonIssue.setText(
                "You are offline. Connect to internet and retry.");

    }

    private void loadDashboardData() {

        if (binding == null) return;

        binding.dashboardRetryButton.setVisibility(View.GONE);

        if (!isInternetAvailable()) {

            showOfflineMessage();

            return;
        }

        binding.dashboardProgressBar.setVisibility(View.VISIBLE);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            binding.dashboardProgressBar.setVisibility(View.GONE);

            binding.dashboardRetryButton.setVisibility(View.GONE);

            binding.txtTotalReports.setText("Please login first");
            binding.txtPendingReports.setText("Pending: 0");
            binding.txtInProgressReports.setText("In Progress: 0");
            binding.txtResolvedReports.setText("Resolved: 0");

            binding.txtMostCommonIssue.setText(
                    "Most Common Issue: None");

            setupPieChart(0, 0, 0);
            setupIssueTypeBarChart(new HashMap<>());

            return;
        }

        db.collection("reports")
                .whereEqualTo(
                        "userId",
                        FirebaseAuth.getInstance()
                                .getCurrentUser()
                                .getUid())
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (binding == null) return;

                    binding.dashboardProgressBar.setVisibility(View.GONE);
                    binding.dashboardRetryButton.setVisibility(View.GONE);

                    int total = 0;
                    int pending = 0;
                    int inProgress = 0;
                    int resolved = 0;

                    Map<String, Integer> issueCounts =
                            new HashMap<>();

                    for (QueryDocumentSnapshot document : querySnapshot) {

                        total++;

                        String status = document.getString("status");
                        String issueType = document.getString("issueType");
                        // Validate report status
                        if (status == null || status.trim().isEmpty()) {
                            status = "Unknown";
                        }

// Validate issue type
                        if (issueType == null || issueType.trim().isEmpty()) {
                            issueType = "Unknown";
                        }

                        if (status != null) {

                            if (status.equalsIgnoreCase("Pending")) {
                                pending++;

                            } else if (status.equalsIgnoreCase("In Progress")) {
                                inProgress++;

                            } else if (status.equalsIgnoreCase("Resolved")) {
                                resolved++;
                            }
                        }

                        if (!issueType.equalsIgnoreCase("Unknown")) {

                            issueCounts.put(
                                    issueType,
                                    issueCounts.getOrDefault(issueType, 0) + 1
                            );
                        }
                    }

                    String mostCommon = "No reports yet";
                    int maxCount = 0;

                    for (Map.Entry<String, Integer> entry :
                            issueCounts.entrySet()) {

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

                    setupPieChart(pending, inProgress, resolved);

                    setupIssueTypeBarChart(issueCounts);
                })
                .addOnFailureListener(e -> {

                    if (binding == null) return;

                    binding.dashboardProgressBar.setVisibility(View.GONE);

                    binding.dashboardRetryButton.setVisibility(View.VISIBLE);

                    binding.txtMostCommonIssue.setText(
                            "Unable to load reports. Please retry.");

                });
    }

    private void setupPieChart(
            int pending,
            int inProgress,
            int resolved) {

        ArrayList<PieEntry> entries = new ArrayList<>();

        if (pending > 0) {
            entries.add(new PieEntry(pending, "Pending"));
        }

        if (inProgress > 0) {
            entries.add(new PieEntry(inProgress, "In Progress"));
        }

        if (resolved > 0) {
            entries.add(new PieEntry(resolved, "Resolved"));
        }

        binding.dashboardPieChart.getDescription().setEnabled(false);

        if (entries.isEmpty()) {

            binding.dashboardPieChart.clear();

            binding.dashboardPieChart.setNoDataText(
                    "No report status data available");

            binding.dashboardPieChart.setNoDataTextColor(Color.GRAY);

            binding.dashboardPieChart.invalidate();

            return;
        }

        PieDataSet dataSet = new PieDataSet(
                entries, "Report Status");

        dataSet.setColors(
                Color.rgb(217, 130, 0),
                Color.rgb(40, 120, 200),
                Color.rgb(32, 128, 74)
        );

        dataSet.setValueTextSize(14f);
        dataSet.setValueTextColor(Color.WHITE);

        PieData data = new PieData(dataSet);

        data.setValueFormatter(
                new PercentFormatter(binding.dashboardPieChart));

        binding.dashboardPieChart.setData(data);
        binding.dashboardPieChart.setUsePercentValues(true);
        binding.dashboardPieChart.setDrawHoleEnabled(true);
        binding.dashboardPieChart.setHoleRadius(40f);
        binding.dashboardPieChart.setTransparentCircleRadius(45f);
        binding.dashboardPieChart.setCenterText("Report Status");
        binding.dashboardPieChart.setCenterTextSize(16f);
        binding.dashboardPieChart.getLegend().setEnabled(true);
        binding.dashboardPieChart.animateY(1000);
        binding.dashboardPieChart.invalidate();
    }

    private void setupIssueTypeBarChart(
            Map<String, Integer> issueCounts) {

        ArrayList<BarEntry> entries = new ArrayList<>();

        String[] issueTypes = {
                "Crack",
                "Garbage",
                "Normal",
                "Pothole"
        };

        for (int i = 0; i < issueTypes.length; i++) {

            int count = 0;

            for (Map.Entry<String, Integer> entry :
                    issueCounts.entrySet()) {

                if (entry.getKey().equalsIgnoreCase(issueTypes[i])) {

                    count = entry.getValue();
                    break;
                }
            }

            entries.add(new BarEntry(i, count));
        }

        BarDataSet dataSet = new BarDataSet(
                entries, "Issue Reports");

        dataSet.setColor(Color.rgb(40, 120, 200));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(12f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        binding.issueTypeBarChart.setData(barData);

        binding.issueTypeBarChart.getDescription().setEnabled(false);
        binding.issueTypeBarChart.getLegend().setEnabled(false);

        XAxis xAxis = binding.issueTypeBarChart.getXAxis();

        xAxis.setValueFormatter(
                new IndexAxisValueFormatter(issueTypes));

        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(11f);

        binding.issueTypeBarChart.getAxisLeft().setAxisMinimum(0f);
        binding.issueTypeBarChart.getAxisLeft().setGranularity(1f);
        binding.issueTypeBarChart.getAxisLeft().setDrawGridLines(true);

        binding.issueTypeBarChart.getAxisRight().setEnabled(false);

        binding.issueTypeBarChart.animateY(1000);
        binding.issueTypeBarChart.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
