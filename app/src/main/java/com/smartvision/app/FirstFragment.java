package com.smartvision.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.smartvision.app.databinding.FragmentFirstBinding;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FirstFragment extends Fragment {

    private FragmentFirstBinding binding;

    private ActivityResultLauncher<String> imagePicker;
    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    private SmartVisionClassifier classifier;
    private ExecutorService executor;

    private Bitmap selectedBitmap;
    private SmartVisionClassifier.Prediction latestPrediction;

    private boolean isSavingReport = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null && binding != null) {
                        try {
                            InputStream stream = requireContext()
                                    .getContentResolver()
                                    .openInputStream(uri);

                            if (stream != null) {
                                Bitmap bitmap = BitmapFactory.decodeStream(stream);
                                stream.close();

                                if (bitmap != null) {
                                    selectedBitmap = bitmap;
                                    latestPrediction = null;

                                    binding.imagePreview.setImageURI(uri);

                                    binding.textImageStatus.setText(
                                            "Gallery image selected. Analyzing..."
                                    );

                                    runAI(bitmap);

                                } else {
                                    binding.textImageStatus.setText(
                                            "Unable to load image."
                                    );
                                }
                            }

                        } catch (IOException e) {
                            binding.textImageStatus.setText(
                                    "Image loading failed."
                            );
                        }
                    }
                }
        );

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                bitmap -> {
                    if (bitmap != null && binding != null) {
                        selectedBitmap = bitmap;
                        latestPrediction = null;

                        binding.imagePreview.setImageBitmap(bitmap);

                        binding.textImageStatus.setText(
                                "Camera image captured. Analyzing..."
                        );

                        runAI(bitmap);
                    }
                }
        );

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean granted =
                            Boolean.TRUE.equals(
                                    result.get(Manifest.permission.ACCESS_FINE_LOCATION)
                            ) ||
                                    Boolean.TRUE.equals(
                                            result.get(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    );

                    if (granted) {
                        saveReportWithLocation();
                    } else {
                        updateStatus(
                                "Location permission denied. Saving report without GPS..."
                        );

                        saveReportToFirestore(null);
                    }
                }
        );
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentFirstBinding.inflate(
                inflater, container, false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        executor = Executors.newSingleThreadExecutor();

        try {
            classifier = new SmartVisionClassifier(requireContext());

        } catch (Exception e) {
            e.printStackTrace();

            binding.textImageStatus.setText(
                    "AI model could not be loaded: " + e.getMessage()
            );
        }

        binding.btnSelectImage.setOnClickListener(v ->
                imagePicker.launch("image/*")
        );

        binding.btnCaptureImage.setOnClickListener(v ->
                cameraLauncher.launch(null)
        );

        binding.btnSaveReport.setOnClickListener(v ->
                requestSaveReport()
        );

        binding.buttonFirst.setOnClickListener(v ->
                NavHostFragment.findNavController(FirstFragment.this)
                        .navigate(
                                R.id.action_FirstFragment_to_DashboardFragment
                        )
        );
    }

    private void runAI(Bitmap bitmap) {

        if (classifier == null || executor == null) {
            updateStatus("AI model is not available.");
            return;
        }

        executor.execute(() -> {
            try {
                SmartVisionClassifier.Prediction prediction =
                        classifier.classify(bitmap);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (binding != null) {

                            if (isValidPrediction(prediction)) {
                                latestPrediction = prediction;

                                binding.textImageStatus.setText(
                                        prediction.getResult()
                                );

                            } else {
                                latestPrediction = null;

                                updateStatus(
                                        "AI returned an invalid prediction. Please try another image."
                                );
                            }
                        }
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        latestPrediction = null;

                        updateStatus(
                                "AI classification failed. Please try again."
                        );
                    });
                }
            }
        });
    }

    private boolean isValidPrediction(
            SmartVisionClassifier.Prediction prediction) {

        if (prediction == null) {
            return false;
        }

        String label = prediction.getLabel();

        if (label == null || label.trim().isEmpty()) {
            return false;
        }

        return label.equalsIgnoreCase("Crack")
                || label.equalsIgnoreCase("Garbage")
                || label.equalsIgnoreCase("Normal")
                || label.equalsIgnoreCase("Pothole");
    }

    private void requestSaveReport() {

        if (isSavingReport) {
            updateStatus("Report is already being saved. Please wait.");
            return;
        }

        if (selectedBitmap == null || selectedBitmap.isRecycled()) {
            updateStatus("Please select or capture a valid image first.");
            return;
        }

        if (latestPrediction == null) {
            updateStatus("Please wait until AI analysis is complete.");
            return;
        }

        if (!isValidPrediction(latestPrediction)) {
            updateStatus("Invalid AI prediction. Please analyze the image again.");
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            updateStatus("Please login before saving a report.");
            return;
        }

        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        isSavingReport = true;

        if (finePermission || coarsePermission) {
            saveReportWithLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void saveReportWithLocation() {

        if (!isAdded()) {
            isSavingReport = false;
            return;
        }

        updateStatus("Getting GPS location...");

        try {
            CancellationTokenSource cancellationTokenSource =
                    new CancellationTokenSource();

            LocationServices.getFusedLocationProviderClient(
                    requireContext()
            ).getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.getToken()
            ).addOnSuccessListener(location -> {

                if (location != null) {
                    saveReportToFirestore(location);
                } else {
                    updateStatus(
                            "GPS location unavailable. Saving without location..."
                    );

                    saveReportToFirestore(null);
                }

            }).addOnFailureListener(e -> {

                updateStatus(
                        "Could not get GPS. Saving report without location..."
                );

                saveReportToFirestore(null);
            });

        } catch (SecurityException e) {

            updateStatus("Location unavailable. Saving report...");

            saveReportToFirestore(null);
        }
    }

    private void saveReportToFirestore(Location location) {

        if (selectedBitmap == null ||
                selectedBitmap.isRecycled() ||
                latestPrediction == null ||
                !isValidPrediction(latestPrediction) ||
                executor == null) {

            isSavingReport = false;

            updateStatus(
                    "Report validation failed. Please select and analyze an image again."
            );

            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            isSavingReport = false;

            updateStatus("Please login before saving a report.");

            return;
        }

        final Bitmap reportBitmap = selectedBitmap;
        final SmartVisionClassifier.Prediction prediction = latestPrediction;
        final String userId = user.getUid();

        final Double latitude =
                location != null ? location.getLatitude() : null;

        final Double longitude =
                location != null ? location.getLongitude() : null;

        updateStatus("Saving report...");

        executor.execute(() -> {

            File imageFile = null;

            try {
                File reportsDirectory = new File(
                        requireContext().getFilesDir(),
                        "reports"
                );

                if (!reportsDirectory.exists() &&
                        !reportsDirectory.mkdirs()) {

                    throw new IOException(
                            "Could not create reports folder."
                    );
                }

                String fileName =
                        "report_" + System.currentTimeMillis() + ".jpg";

                imageFile = new File(reportsDirectory, fileName);

                try (FileOutputStream outputStream =
                             new FileOutputStream(imageFile)) {

                    boolean compressed = reportBitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            90,
                            outputStream
                    );

                    if (!compressed) {
                        throw new IOException(
                                "Image compression failed."
                        );
                    }
                }

                String dateTime = new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        Locale.getDefault()
                ).format(new Date());

                String imageHash = calculateImageHash(reportBitmap);

                Map<String, Object> report = new HashMap<>();

                report.put("userId", userId);
                report.put("imageHash", imageHash);
                report.put("issueType", prediction.getLabel());
                report.put("confidence", (double) prediction.getConfidence());
                report.put("severity", prediction.getSeverity());
                report.put("imageLocalPath", imageFile.getAbsolutePath());
                report.put("dateTime", dateTime);
                report.put("status", "Pending");
                report.put("latitude", latitude);
                report.put("longitude", longitude);
                report.put("locationAvailable", location != null);
                report.put("createdAt", FieldValue.serverTimestamp());

                final File savedImageFile = imageFile;

                FirebaseFirestore firestore = FirebaseFirestore.getInstance();

                firestore.collection("reports")
                        .whereEqualTo("userId", userId)
                        .whereEqualTo("imageHash", imageHash)
                        .get()
                        .addOnSuccessListener(querySnapshot -> {

                            if (!querySnapshot.isEmpty()) {

                                if (savedImageFile.exists()) {
                                    // Delete the new local copy because this image
                                    // already has a report saved in Firestore.
                                    //noinspection ResultOfMethodCallIgnored
                                    savedImageFile.delete();
                                }

                                isSavingReport = false;

                                updateStatus(
                                        "This image has already been reported. Duplicate report blocked."
                                );

                                return;
                            }

                            firestore.collection("reports")
                                    .add(report)
                                    .addOnSuccessListener(documentReference -> {

                                        isSavingReport = false;

                                        updateStatus(
                                                "Report saved successfully!\n" +
                                                        "Report ID: " +
                                                        documentReference.getId() +
                                                        "\nStatus: Pending"
                                        );
                                    })
                                    .addOnFailureListener(e -> {

                                        isSavingReport = false;

                                        e.printStackTrace();

                                        updateStatus(
                                                "Firestore save failed. Please check your internet connection."
                                        );
                                    });
                        })
                        .addOnFailureListener(e -> {

                            isSavingReport = false;

                            e.printStackTrace();

                            updateStatus(
                                    "Could not check duplicate image. Please check your internet connection and try again."
                            );
                        });

            } catch (Exception e) {
                e.printStackTrace();

                isSavingReport = false;

                updateStatus(
                        "Report could not be saved. Please try again."
                );
            }
        });
    }

    private String calculateImageHash(Bitmap bitmap)
            throws NoSuchAlgorithmException {

        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        for (int pixel : pixels) {
            digest.update((byte) (pixel >> 24));
            digest.update((byte) (pixel >> 16));
            digest.update((byte) (pixel >> 8));
            digest.update((byte) pixel);
        }

        byte[] hashBytes = digest.digest();

        StringBuilder hashString = new StringBuilder();

        for (byte hashByte : hashBytes) {
            hashString.append(String.format(
                    Locale.US,
                    "%02x",
                    hashByte & 0xff
            ));
        }

        return hashString.toString();
    }

    private void updateStatus(String message) {

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (binding != null) {
                    binding.textImageStatus.setText(message);
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        if (classifier != null) {
            classifier.close();
            classifier = null;
        }

        selectedBitmap = null;
        latestPrediction = null;
        isSavingReport = false;
        binding = null;
    }
}