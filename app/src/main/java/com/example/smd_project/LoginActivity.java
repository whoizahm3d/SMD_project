package com.example.smd_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityLoginBinding;
import com.example.smd_project.models.User;
import com.example.smd_project.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private SessionManager sessionManager;
    private FirebaseSyncHelper syncHelper;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        sessionManager = new SessionManager(this);
        syncHelper = new FirebaseSyncHelper(this);
        dbHelper = new DatabaseHelper(this);

        binding.btnLoginSubmit.setOnClickListener(v -> performLogin());

        binding.tvForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class))
        );

        binding.tvGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            finish();
        });
    }

    private void performLogin() {
        String email = binding.etLoginEmail.getText().toString().trim();
        String password = binding.etLoginPassword.getText().toString().trim();

        if (email.isEmpty()) {
            binding.etLoginEmail.setError("Email is required");
            binding.etLoginEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            binding.etLoginPassword.setError("Password is required");
            binding.etLoginPassword.requestFocus();
            return;
        }

        binding.btnLoginSubmit.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        // CHECK EMAIL VERIFICATION
                        if (!firebaseUser.isEmailVerified()) {
                            binding.btnLoginSubmit.setEnabled(true);
                            mAuth.signOut();

                            new AlertDialog.Builder(LoginActivity.this)
                                    .setTitle("Email Not Verified")
                                    .setMessage("Your email address (" + email + ") has not been verified yet.\n\nPlease check your inbox/spam folder and click the verification link before logging in.")
                                    .setPositiveButton("Resend Email", (dialog, which) -> {
                                        firebaseUser.sendEmailVerification().addOnCompleteListener(task ->
                                                Toast.makeText(LoginActivity.this, "Verification email resent!", Toast.LENGTH_SHORT).show()
                                        );
                                    })
                                    .setNegativeButton("OK", null)
                                    .show();
                            return;
                        }

                        String uid = firebaseUser.getUid();
                        syncHelper.downloadAllData(uid, success -> {
                            User user = dbHelper.getUser(uid);
                            String userName = (user != null) ? user.getName() : email.split("@")[0];
                            sessionManager.saveUser(uid, userName, email);

                            Toast.makeText(LoginActivity.this, "Welcome back, " + userName + "!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(LoginActivity.this, MainActivity.class));
                            finish();
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    binding.btnLoginSubmit.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "Login Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
