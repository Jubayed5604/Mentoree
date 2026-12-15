package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import java.util.HashMap;
import java.util.Map;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "email";

    private TextInputLayout nameLayout, emailLayout, phoneLayout, passwordLayout, confirmLayout;
    private TextInputEditText nameInput, emailInput, phoneInput, passwordInput, confirmInput;
    private MaterialButton registerButton;
    private CircularProgressIndicator progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        phoneLayout = findViewById(R.id.phoneLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmLayout = findViewById(R.id.confirmLayout);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        phoneInput = findViewById(R.id.phoneInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        registerButton = findViewById(R.id.registerButton);
        progress = findViewById(R.id.progress);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.loginLink).setOnClickListener(v -> finish());
        registerButton.setOnClickListener(v -> register());
    }

    private void register() {
        String name = Ui.text(nameInput);
        String email = Ui.text(emailInput).toLowerCase();
        String phone = Ui.text(phoneInput);
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        String confirm = confirmInput.getText() == null ? "" : confirmInput.getText().toString();

        nameLayout.setError(null);
        emailLayout.setError(null);
        phoneLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        boolean ok = true;
        if (name.length() < 2) {
            nameLayout.setError(getString(R.string.error_name_required));
            ok = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        if (!phone.matches("^\\+?[0-9 ()-]{7,20}$")) {
            phoneLayout.setError(getString(R.string.error_phone_invalid));
            ok = false;
        }
        if (password.length() < 6) {
            passwordLayout.setError(getString(R.string.error_password_short));
            ok = false;
        }
        if (!password.equals(confirm)) {
            confirmLayout.setError(getString(R.string.error_password_mismatch));
            ok = false;
        }
        if (!ok) return;

        Ui.hideKeyboard(this);
        setLoading(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> saveProfile(name, email, phone))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    if (e instanceof FirebaseAuthUserCollisionException) {
                        emailLayout.setError(getString(R.string.error_email_taken));
                    } else if (e instanceof FirebaseAuthWeakPasswordException) {
                        passwordLayout.setError(getString(R.string.error_password_short));
                    } else {
                        Ui.snack(this, e.getMessage() == null ? getString(R.string.error_generic) : e.getMessage());
                    }
                });
    }

    private void saveProfile(String name, String email, String phone) {
        String userKey = Db.key(email);
        Map<String, Object> updates = new HashMap<>();
        String base = "Users/" + userKey + "/";
        updates.put(base + "RegistrationPageInformation/name", name);
        updates.put(base + "RegistrationPageInformation/email", email);
        updates.put(base + "RegistrationPageInformation/phone", phone);
        updates.put(base + "RegistrationPageInformation/profilePictureUrl", "");
        updates.put(base + "RegistrationPageInformation/coverPhotoUrl", "");
        updates.put(base + "Information/contact", phone);
        updates.put("SearchALL/" + Db.safeKey(name) + "/" + userKey + "/Name", name);
        updates.put("SearchALL/" + Db.safeKey(name) + "/" + userKey + "/Email", email);
        // The password is never written to the database; Firebase Authentication keeps it.

        Db.root().updateChildren(updates).addOnCompleteListener(task -> {
            setLoading(false);
            // The account exists in Firebase Auth either way; sign out so the user logs in fresh.
            FirebaseAuth.getInstance().signOut();
            if (task.isSuccessful()) {
                Ui.toast(this, R.string.account_created);
            } else {
                Ui.toast(this, R.string.error_profile_save);
            }
            Intent intent = new Intent(this, LoginActivity.class);
            intent.putExtra(EXTRA_EMAIL, email);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        registerButton.setEnabled(!loading);
        registerButton.setText(loading ? "" : getString(R.string.create_account));
    }
}
