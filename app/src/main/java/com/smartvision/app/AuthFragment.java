
package com.smartvision.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.firebase.auth.FirebaseAuth;

public class AuthFragment extends Fragment {

    private EditText editEmail, editPassword;
    private Button btnLogin, btnSignup;
    private TextView textAuthStatus;
    private FirebaseAuth firebaseAuth;

    public AuthFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(R.layout.fragment_auth, container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        editEmail = view.findViewById(R.id.editEmail);
        editPassword = view.findViewById(R.id.editPassword);
        btnLogin = view.findViewById(R.id.btnLogin);
        btnSignup = view.findViewById(R.id.btnSignup);
        textAuthStatus = view.findViewById(R.id.textAuthStatus);

        firebaseAuth = FirebaseAuth.getInstance();

        btnLogin.setOnClickListener(v -> loginUser());
        btnSignup.setOnClickListener(v -> signupUser());
    }

    private void loginUser() {

        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            editEmail.setError("Enter email");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            editPassword.setError("Enter password");
            return;
        }

        textAuthStatus.setText("Logging in...");

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {

                    if (task.isSuccessful()) {
                        textAuthStatus.setText("Login successful!");

                        NavController navController =
                                Navigation.findNavController(requireView());

                        navController.navigate(R.id.action_AuthFragment_to_FirstFragment);

                    } else {
                        textAuthStatus.setText(
                                "Login failed: " +
                                        task.getException().getMessage());
                    }
                });
    }

    private void signupUser() {

        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            editEmail.setError("Enter email");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            editPassword.setError("Enter password");
            return;
        }

        if (password.length() < 6) {
            editPassword.setError("Password must be at least 6 characters");
            return;
        }

        textAuthStatus.setText("Creating account...");

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {

                    if (task.isSuccessful()) {
                        textAuthStatus.setText("Account created successfully!");

                        NavController navController =
                                Navigation.findNavController(requireView());

                        navController.navigate(R.id.action_AuthFragment_to_FirstFragment);

                    } else {
                        textAuthStatus.setText(
                                "Signup failed: " +
                                        task.getException().getMessage());
                    }
                });
    }
}
