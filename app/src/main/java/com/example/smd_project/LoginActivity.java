package com.example.smd_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityLoginBinding;
import com.example.smd_project.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        syncHelper = new FirebaseSyncHelper(this);
        sessionManager = new SessionManager(this);

        binding.btnLoginSubmit.setOnClickListener(v -> performLogin());
        binding.tvGoToRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        binding.tvForgotPassword.setOnClickListener(v -> performPasswordReset());
    }

    private void performLogin() {
        String input = binding.etLoginEmail.getText().toString().trim();
        String password = binding.etLoginPassword.getText().toString().trim();

        if (input.isEmpty()) {
            binding.etLoginEmail.setError("Email or Username is required");
            binding.etLoginEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            binding.etLoginPassword.setError("Password is required");
            binding.etLoginPassword.requestFocus();
            return;
        }

        if (!input.contains("@")) {
            // Username Login Flow -> Lookup /usernames/{username}
            String username = input.toLowerCase(Locale.US);
            FirebaseDatabase.getInstance().getReference("usernames").child(username)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if (snapshot.exists()) {
                                String uid = snapshot.getValue(String.class);
                                if (uid != null) {
                                    fetchEmailAndSignIn(uid, password);
                                } else {
                                    binding.etLoginEmail.setError("Username not found");
                                    binding.etLoginEmail.requestFocus();
                                }
                            } else {
                                binding.etLoginEmail.setError("Username not found");
                                binding.etLoginEmail.requestFocus();
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(LoginActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            // Standard Email Login Flow
            signInWithEmailAndPassword(input, password);
        }
    }

    private void fetchEmailAndSignIn(String uid, String password) {
        FirebaseDatabase.getInstance().getReference("users").child(uid).child("profile").child("email")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String email = snapshot.getValue(String.class);
                            if (email != null) {
                                signInWithEmailAndPassword(email, password);
                            } else {
                                binding.etLoginEmail.setError("Could not resolve email");
                            }
                        } else {
                            binding.etLoginEmail.setError("User profile not found");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(LoginActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void signInWithEmailAndPassword(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser fbUser = mAuth.getCurrentUser();
                    if (fbUser != null) {
                        if (!fbUser.isEmailVerified()) {
                            Toast.makeText(LoginActivity.this, "Please verify your email address before signing in.", Toast.LENGTH_LONG).show();
                            mAuth.signOut();
                        } else {
                            String uid = fbUser.getUid();
                            sessionManager.saveUser(uid, fbUser.getDisplayName(), fbUser.getEmail());
                            syncHelper.downloadAllData(uid, success -> {
                                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            });
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(LoginActivity.this, "Login Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void performPasswordReset() {
        String input = binding.etLoginEmail.getText().toString().trim();
        if (input.isEmpty()) {
            binding.etLoginEmail.setError("Enter email to reset password");
            binding.etLoginEmail.requestFocus();
            return;
        }

        if (!input.contains("@")) {
            Toast.makeText(this, "Please enter a valid email address for password reset", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.sendPasswordResetEmail(input)
                .addOnSuccessListener(unused -> Toast.makeText(LoginActivity.this, "Password reset email sent to " + input, Toast.LENGTH_LONG).show())
                .addOnFailureListener(e -> Toast.makeText(LoginActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
