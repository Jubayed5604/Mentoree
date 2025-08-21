package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class New_password_set extends AppCompatActivity {
    private Button saveButton;
    private EditText newPasswordField, confirmPasswordField;
    private ProgressBar progressBar;
    private DatabaseReference databaseReference;
    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_password_set);

        // Retrieve the email passed from the OTP page
        email = getIntent().getStringExtra("email");

        saveButton = findViewById(R.id.save_button);
        newPasswordField = findViewById(R.id.new_pass1);
        confirmPasswordField = findViewById(R.id.new_pass2);
        progressBar = findViewById(R.id.progressbar);

        saveButton.setOnClickListener(v -> {
            String newPassword = newPasswordField.getText().toString().trim();
            String confirmPassword = confirmPasswordField.getText().toString().trim();

            // Validate input fields
            if (isInputValid(newPassword, confirmPassword)) {
                progressBar.setVisibility(View.VISIBLE);
                saveButton.setEnabled(false);
                updatePassword(newPassword);
            }
        });
    }

    // Helper method to validate input fields
    private boolean isInputValid(String newPassword, String confirmPassword) {
        if (newPassword.isEmpty() || confirmPassword.isEmpty()) {
            showToast("Please enter both passwords");
            return false;
        } else if (!newPassword.equals(confirmPassword)) {
            showToast("Passwords do not match");
            return false;
        } else if (newPassword.length() < 6) {
            showToast("Password must be at least 6 characters long");
            return false;
        }
        return true;
    }

    // Helper method to display toast messages
    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void updatePassword(String newPassword) {
        // Sanitize email for Firebase
        String sanitizedEmail = email.replace(".", ",");
        databaseReference = FirebaseDatabase.getInstance().getReference("Users");
        databaseReference.child(sanitizedEmail).child("RegistrationPageInformation").child("password").setValue(newPassword)
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    saveButton.setEnabled(true);
                    if (task.isSuccessful()) {
                        showToast("Password successfully updated");
                        navigateToLogin();
                    } else {
                        showToast("Failed to update password. Please try again.");
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    saveButton.setEnabled(true);
                    showToast("Error: " + e.getMessage());
                });
    }

    // Navigate to LoginActivity
    private void navigateToLogin() {
        Intent intent = new Intent(New_password_set.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}
