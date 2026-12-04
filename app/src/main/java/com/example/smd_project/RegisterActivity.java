package com.example.smd_project;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityRegisterBinding;
import com.example.smd_project.models.User;
import com.example.smd_project.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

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

        binding.btnRegisterSubmit.setOnClickListener(v -> performRegistration());
        binding.tvRegisterLoginLink.setOnClickListener(v -> finish());
    }

    private void setupSpinners() {
        String[] genders = {"Select Gender", "Male", "Female", "Other"};
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders);
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spRegisterGender.setAdapter(genderAdapter);

        String[] accountTypes = {"Main Account", "Cash", "Bank Account", "Credit Card", "Easypaisa", "JazzCash"};
        ArrayAdapter<String> accountAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, accountTypes);
        accountAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spRegisterAccountType.setAdapter(accountAdapter);
    }

    private void performRegistration() {
        String name = binding.etRegisterName.getText().toString().trim();
        String username = binding.etRegisterUsername.getText().toString().trim().toLowerCase(Locale.US);
        String email = binding.etRegisterEmail.getText().toString().trim();
        String password = binding.etRegisterPassword.getText().toString().trim();
        String gender = binding.spRegisterGender.getSelectedItem() != null ? binding.spRegisterGender.getSelectedItem().toString() : "";
        String ageStr = binding.etRegisterAge.getText().toString().trim();
        String accountType = binding.spRegisterAccountType.getSelectedItem() != null ? binding.spRegisterAccountType.getSelectedItem().toString() : "Main Account";

        if (name.isEmpty()) {
            binding.etRegisterName.setError("Full name is required");
            binding.etRegisterName.requestFocus();
            return;
        }

        if (!name.matches("^[a-zA-Z\\s]+$")) {
            binding.etRegisterName.setError("Name must contain letters only");
            binding.etRegisterName.requestFocus();
            return;
        }

        if (username.isEmpty()) {
            binding.etRegisterUsername.setError("Username is required");
            binding.etRegisterUsername.requestFocus();
            return;
        }

        if (!username.matches("^[a-z0-9_]{3,20}$")) {
            binding.etRegisterUsername.setError("3-20 chars, lowercase, numbers & _ only");
            binding.etRegisterUsername.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            binding.etRegisterEmail.setError("Email is required");
            binding.etRegisterEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            binding.etRegisterPassword.setError("Password must be at least 6 characters");
            binding.etRegisterPassword.requestFocus();
            return;
        }

        if (binding.spRegisterGender.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ageStr.isEmpty()) {
            binding.etRegisterAge.setError("Age is required");
            binding.etRegisterAge.requestFocus();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age <= 0 || age > 120) {
                binding.etRegisterAge.setError("Enter valid age (1-120)");
                binding.etRegisterAge.requestFocus();
                return;
            }
        } catch (Exception e) {
            binding.etRegisterAge.setError("Age must be an integer");
            binding.etRegisterAge.requestFocus();
            return;
        }

        // Check Username Uniqueness in Firebase /usernames/{username}
        DatabaseReference usernameRef = FirebaseDatabase.getInstance().getReference("usernames").child(username);
        usernameRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    binding.etRegisterUsername.setError("Username already taken");
                    binding.etRegisterUsername.requestFocus();
                } else {
                    createFirebaseAccount(name, username, email, password, gender, age, accountType);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RegisterActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createFirebaseAccount(String name, String username, String email, String password, String gender, int age, String accountType) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser fbUser = mAuth.getCurrentUser();
                    if (fbUser != null) {
                        String uid = fbUser.getUid();

                        // Write /usernames/{username} = uid
                        FirebaseDatabase.getInstance().getReference("usernames").child(username).setValue(uid);

                        User newUser = new User(uid, name, username, email, gender, age, accountType);
                        dbHelper.insertUser(newUser);
                        syncHelper.uploadUser(newUser);
                        dbHelper.seedDefaultCategories(uid);

                        fbUser.sendEmailVerification()
                                .addOnSuccessListener(unused -> Toast.makeText(RegisterActivity.this, "Registration successful! Verification email sent to " + email, Toast.LENGTH_LONG).show())
                                .addOnFailureListener(e -> Toast.makeText(RegisterActivity.this, "Failed to send verification email: " + e.getMessage(), Toast.LENGTH_SHORT).show());

                        mAuth.signOut();
                        finish();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(RegisterActivity.this, "Registration Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
