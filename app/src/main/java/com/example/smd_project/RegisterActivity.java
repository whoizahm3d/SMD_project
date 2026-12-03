package com.example.smd_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityRegisterBinding;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.User;
import com.example.smd_project.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        dbHelper = new DatabaseHelper(this);
        syncHelper = new FirebaseSyncHelper(this);
        sessionManager = new SessionManager(this);

        setupSpinners();

        binding.btnRegisterSubmit.setOnClickListener(v -> performRegister());

        binding.tvGoToLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void setupSpinners() {
        // Gender Spinner
        String[] genders = {"Select Gender", "Male", "Female", "Other"};
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders);
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spGender.setAdapter(genderAdapter);

        // Account Type Spinner Dropdown
        String[] accountTypes = {
                "Select Account Type",
                "HDFC Salary Card",
                "Cash / Bank Account",
                "Meezan Bank",
                "Easypaisa",
                "JazzCash",
                "Meezan Wallet"
        };
        ArrayAdapter<String> accountAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, accountTypes);
        accountAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spAccountType.setAdapter(accountAdapter);
    }

    private void performRegister() {
        String name = binding.etRegisterName.getText().toString().trim();
        String gender = binding.spGender.getSelectedItem() != null ? binding.spGender.getSelectedItem().toString() : "";
        String ageStr = binding.etRegisterAge.getText().toString().trim();
        String accountType = binding.spAccountType.getSelectedItem() != null ? binding.spAccountType.getSelectedItem().toString() : "";
        String email = binding.etRegisterEmail.getText().toString().trim();
        String password = binding.etRegisterPassword.getText().toString().trim();
        String confirmPassword = binding.etRegisterConfirmPassword.getText().toString().trim();

        // 1. Name Validation (ONLY letters and spaces, e.g. "ali 123" REJECTED)
        if (name.isEmpty()) {
            binding.etRegisterName.setError("Name is required");
            binding.etRegisterName.requestFocus();
            return;
        }

        if (!name.matches("^[a-zA-Z\\s]+$")) {
            binding.etRegisterName.setError("Name must contain letters only (no numbers or symbols)");
            binding.etRegisterName.requestFocus();
            return;
        }

        // 2. Gender Selection Validation
        if (binding.spGender.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Age Validation (Integer only, positive)
        if (ageStr.isEmpty()) {
            binding.etRegisterAge.setError("Age is required");
            binding.etRegisterAge.requestFocus();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age <= 0 || age > 120) {
                binding.etRegisterAge.setError("Enter a valid age (1-120)");
                binding.etRegisterAge.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            binding.etRegisterAge.setError("Age must be an integer number");
            binding.etRegisterAge.requestFocus();
            return;
        }

        // 4. Account Type Validation
        if (binding.spAccountType.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select an account type", Toast.LENGTH_SHORT).show();
            return;
        }

        // 5. Email Validation
        if (email.isEmpty()) {
            binding.etRegisterEmail.setError("Email is required");
            binding.etRegisterEmail.requestFocus();
            return;
        }

        // 6. Password Validation
        if (password.length() < 6) {
            binding.etRegisterPassword.setError("Password must be at least 6 characters");
            binding.etRegisterPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.etRegisterConfirmPassword.setError("Passwords do not match");
            binding.etRegisterConfirmPassword.requestFocus();
            return;
        }

        binding.btnRegisterSubmit.setEnabled(false);

        // Firebase User Creation
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        String uid = firebaseUser.getUid();

                        User newUser = new User(uid, name, email, gender, age, accountType);
                        dbHelper.insertUser(newUser);
                        syncHelper.uploadUser(newUser);

                        List<Category> defaultCategories = dbHelper.seedDefaultCategories(uid);
                        for (Category c : defaultCategories) {
                            syncHelper.uploadCategory(c);
                        }

                        // Send Email Verification
                        firebaseUser.sendEmailVerification()
                                .addOnCompleteListener(task -> {
                                    FirebaseAuth.getInstance().signOut();

                                    new AlertDialog.Builder(RegisterActivity.this)
                                            .setTitle("Account Created Successfully!")
                                            .setMessage("A verification email has been sent to " + email + ".\n\nPlease check your inbox/spam folder and click the verification link before logging in.")
                                            .setPositiveButton("OK / Sign In", (dialog, which) -> {
                                                startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                                finish();
                                            })
                                            .setCancelable(false)
                                            .show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    binding.btnRegisterSubmit.setEnabled(true);
                    Toast.makeText(RegisterActivity.this, "Registration Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
