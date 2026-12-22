
package com.smartvision.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.smartvision.app.databinding.FragmentFirstBinding;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FirstFragment extends Fragment {

    private FragmentFirstBinding binding;

    private ActivityResultLauncher<String> imagePicker;

    private ActivityResultLauncher<Void> cameraLauncher;

    private SmartVisionClassifier classifier;

    private ExecutorService executor;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Gallery image picker
        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null && binding != null) {

                        binding.imagePreview.setImageURI(uri);

                        binding.textImageStatus.setText(
                                "Gallery image selected. Analyzing..."
                        );

                        try {
                            InputStream stream = requireContext()
                                    .getContentResolver()
                                    .openInputStream(uri);

                            if (stream != null) {
                                Bitmap bitmap =
                                        BitmapFactory.decodeStream(stream);

                                stream.close();

                                if (bitmap != null) {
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

        // Camera launcher
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                bitmap -> {
                    if (bitmap != null && binding != null) {

                        binding.imagePreview.setImageBitmap(bitmap);

                        binding.textImageStatus.setText(
                                "Camera image captured. Analyzing..."
                        );

                        runAI(bitmap);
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

        // Load AI classifier
        try {
            classifier = new SmartVisionClassifier(requireContext());

        } catch (Exception e) {
            e.printStackTrace();

            binding.textImageStatus.setText(
                    "AI model could not be loaded: " + e.getMessage()
            );
        }

        // Gallery button
        binding.btnSelectImage.setOnClickListener(v -> {
            imagePicker.launch("image/*");
        });

        // Camera button
        binding.btnCaptureImage.setOnClickListener(v -> {
            cameraLauncher.launch(null);
        });

        // Next screen button
        binding.buttonFirst.setOnClickListener(v ->
                NavHostFragment.findNavController(FirstFragment.this)
                        .navigate(
                                R.id.action_FirstFragment_to_SecondFragment
                        )
        );
    }

    // AI image classification
    private void runAI(Bitmap bitmap) {

        if (classifier == null || executor == null) {
            if (binding != null) {
                binding.textImageStatus.setText(
                        "AI model is not available."
                );
            }
            return;
        }

        executor.execute(() -> {

            try {
                SmartVisionClassifier.Prediction prediction =
                        classifier.classify(bitmap);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {

                        if (binding != null) {
                            binding.textImageStatus.setText(
                                    prediction.getResult()
                            );
                        }
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {

                        if (binding != null) {
                            binding.textImageStatus.setText(
                                    "AI classification failed."
                            );
                        }
                    });
                }
            }
        });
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

        binding = null;
    }
}
