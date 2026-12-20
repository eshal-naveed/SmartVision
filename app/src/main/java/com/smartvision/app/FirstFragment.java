
package com.smartvision.app;

import android.graphics.Bitmap;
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

public class FirstFragment extends Fragment {

    private FragmentFirstBinding binding;

    private ActivityResultLauncher<String> imagePicker;

    private ActivityResultLauncher<Void> cameraLauncher;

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
                                "Gallery image selected successfully!"
                        );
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
                                "Camera image captured successfully!"
                        );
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
