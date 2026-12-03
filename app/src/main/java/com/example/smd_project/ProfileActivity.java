package com.example.smd_project;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityProfileBinding;
import com.example.smd_project.models.User;
import com.example.smd_project.utils.ImageUtils;
import com.example.smd_project.utils.SessionManager;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;
    private User currentUser;
    private String currentPhotoBase64 = "";

    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    processSelectedImage(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);
        syncHelper = new FirebaseSyncHelper(this);
        sessionManager = new SessionManager(this);

        binding.btnBackProfile.setOnClickListener(v -> finish());

        setupGenderSpinner();
        loadUserProfile();

        binding.btnChangePhoto.setOnClickListener(v -> mGetContent.launch("image/*"));

        binding.btnRemovePhoto.setOnClickListener(v -> {
            currentPhotoBase64 = "";
            renderAvatar();
        });

        binding.btnSaveProfile.setOnClickListener(v -> saveProfileChanges());

        binding.btnChangeEmail.setOnClickListener(v -> showChangeEmailDialog());

        binding.btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        binding.btnLogoutProfile.setOnClickListener(v -> showLogoutDialog());
    }

    private void setupGenderSpinner() {
        String[] genders = {"Select Gender", "Male", "Female", "Other"};
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, genders);
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spProfileGender.setAdapter(genderAdapter);
    }

    private void loadUserProfile() {
        String uid = sessionManager.getUserId();
        if (uid == null) return;

        currentUser = dbHelper.getUser(uid);
        if (currentUser == null) return;

        binding.etProfileName.setText(currentUser.getName());
        binding.etProfileAge.setText(String.valueOf(currentUser.getAge()));
        binding.etProfileAccountName.setText(currentUser.getAccountName());
        binding.tvProfileEmail.setText(currentUser.getEmail());

        if (currentUser.getGender() != null) {
            String g = currentUser.getGender();
            if (g.equalsIgnoreCase("Male")) binding.spProfileGender.setSelection(1);
            else if (g.equalsIgnoreCase("Female")) binding.spProfileGender.setSelection(2);
            else if (g.equalsIgnoreCase("Other")) binding.spProfileGender.setSelection(3);
        }

        currentPhotoBase64 = (currentUser.getPhoto() != null) ? currentUser.getPhoto() : "";
        renderAvatar();
    }

    private void processSelectedImage(Uri uri) {
        try {
            Bitmap src = ImageUtils.getBitmapFromUri(this, uri);
            if (src != null) {
                Bitmap scaled = ImageUtils.cropAndScaleSquare(src, 256);
                currentPhotoBase64 = ImageUtils.bitmapToBase64(scaled);
                renderAvatar();
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void renderAvatar() {
        if (currentPhotoBase64 != null && !currentPhotoBase64.trim().isEmpty()) {
            Bitmap bitmap = ImageUtils.base64ToBitmap(currentPhotoBase64);
            if (bitmap != null) {
                binding.ivProfileAvatar.setImageBitmap(bitmap);
                binding.tvProfileAvatarInitial.setVisibility(View.GONE);
                binding.btnRemovePhoto.setVisibility(View.VISIBLE);
                return;
            }
        }

        // Fallback to First Initial
        binding.ivProfileAvatar.setImageBitmap(null);
        binding.tvProfileAvatarInitial.setVisibility(View.VISIBLE);
        binding.btnRemovePhoto.setVisibility(View.GONE);

        String name = binding.etProfileName.getText().toString().trim();
        String initial = (name.length() > 0) ? name.substring(0, 1).toUpperCase() : "U";
        binding.tvProfileAvatarInitial.setText(initial);
    }

    private void saveProfileChanges() {
        if (currentUser == null) return;

        String name = binding.etProfileName.getText().toString().trim();
        String gender = binding.spProfileGender.getSelectedItem() != null ? binding.spProfileGender.getSelectedItem().toString() : "";
        String ageStr = binding.etProfileAge.getText().toString().trim();
        String accountName = binding.etProfileAccountName.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etProfileName.setError("Name is required");
            binding.etProfileName.requestFocus();
            return;
        }

        if (!name.matches("^[a-zA-Z\\s]+$")) {
            binding.etProfileName.setError("Name must contain letters only");
            binding.etProfileName.requestFocus();
            return;
        }

        if (binding.spProfileGender.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ageStr.isEmpty()) {
            binding.etProfileAge.setError("Age is required");
            binding.etProfileAge.requestFocus();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age <= 0 || age > 120) {
                binding.etProfileAge.setError("Enter valid age (1-120)");
                binding.etProfileAge.requestFocus();
                return;
            }
        } catch (Exception e) {
            binding.etProfileAge.setError("Age must be an integer");
            binding.etProfileAge.requestFocus();
            return;
        }

        if (accountName.isEmpty()) {
            binding.etProfileAccountName.setError("Default account name is required");
            binding.etProfileAccountName.requestFocus();
            return;
        }

        currentUser.setName(name);
        currentUser.setGender(gender);
        currentUser.setAge(age);
        currentUser.setAccountName(accountName);
        currentUser.setPhoto(currentPhotoBase64);

        dbHelper.insertUser(currentUser);
        syncHelper.uploadUser(currentUser);

        sessionManager.saveUser(currentUser.getUid(), name, currentUser.getEmail());

        Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showChangeEmailDialog() {
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_transaction, null); // Reuse dark layout
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        // Custom Email Dialog view binding
        view.findViewById(R.id.llCategoryBudgetInfo).setVisibility(View.GONE);
        view.findViewById(R.id.spCategory).setVisibility(View.GONE);
        view.findViewById(R.id.tvDate).setVisibility(View.GONE);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        EditText etNewEmail = view.findViewById(R.id.etAmount);
        EditText etCurrentPass = view.findViewById(R.id.etAccountName);

        tvTitle.setText("Change Email Address");
        etNewEmail.setHint("New Email Address");
        etNewEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        etCurrentPass.setHint("Current Password");
        etCurrentPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        view.findViewById(R.id.btnSaveTransaction).setOnClickListener(v -> {
            String newEmail = etNewEmail.getText().toString().trim();
            String currentPassword = etCurrentPass.getText().toString().trim();

            if (newEmail.isEmpty()) {
                etNewEmail.setError("Enter new email");
                etNewEmail.requestFocus();
                return;
            }

            if (currentPassword.isEmpty()) {
                etCurrentPass.setError("Current password is required");
                etCurrentPass.requestFocus();
                return;
            }

            AuthCredential credential = EmailAuthProvider.getCredential(fbUser.getEmail(), currentPassword);
            fbUser.reauthenticate(credential)
                    .addOnSuccessListener(unused -> {
                        fbUser.verifyBeforeUpdateEmail(newEmail)
                                .addOnSuccessListener(unused2 -> {
                                    Toast.makeText(ProfileActivity.this, "Verification email sent to " + newEmail + ". Please confirm from your inbox.", Toast.LENGTH_LONG).show();
                                    dialog.dismiss();
                                })
                                .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Re-authentication failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        view.findViewById(R.id.btnCancelTransaction).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showChangePasswordDialog() {
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_transaction, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        view.findViewById(R.id.llCategoryBudgetInfo).setVisibility(View.GONE);
        view.findViewById(R.id.spCategory).setVisibility(View.GONE);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        EditText etCurrentPass = view.findViewById(R.id.etAmount);
        EditText etNewPass = view.findViewById(R.id.etAccountName);
        EditText etConfirmPass = view.findViewById(R.id.etDescription);

        tvTitle.setText("Change Password");
        etCurrentPass.setHint("Current Password");
        etCurrentPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        etNewPass.setHint("New Password (min 6 chars)");
        etNewPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        etConfirmPass.setHint("Confirm New Password");
        etConfirmPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        view.findViewById(R.id.btnSaveTransaction).setOnClickListener(v -> {
            String currentPass = etCurrentPass.getText().toString().trim();
            String newPass = etNewPass.getText().toString().trim();
            String confirmPass = etConfirmPass.getText().toString().trim();

            if (currentPass.isEmpty()) {
                etCurrentPass.setError("Current password is required");
                etCurrentPass.requestFocus();
                return;
            }

            if (newPass.length() < 6) {
                etNewPass.setError("Password must be at least 6 characters");
                etNewPass.requestFocus();
                return;
            }

            if (!newPass.equals(confirmPass)) {
                etConfirmPass.setError("Passwords do not match");
                etConfirmPass.requestFocus();
                return;
            }

            AuthCredential credential = EmailAuthProvider.getCredential(fbUser.getEmail(), currentPass);
            fbUser.reauthenticate(credential)
                    .addOnSuccessListener(unused -> {
                        fbUser.updatePassword(newPass)
                                .addOnSuccessListener(unused2 -> {
                                    Toast.makeText(ProfileActivity.this, "Password updated successfully!", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                })
                                .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Re-authentication failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        view.findViewById(R.id.btnCancelTransaction).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Log Out", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    sessionManager.logout();
                    Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
