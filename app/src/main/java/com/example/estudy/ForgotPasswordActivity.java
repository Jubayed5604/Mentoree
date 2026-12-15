package com.example.estudy;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;

/**
 * Sends a secure password-reset link through Firebase Authentication.
 *
 * This replaces the old OTP flow, which emailed codes from a Gmail account whose password was
 * written in the source code, kept the code in the app where it could be read, and changed only a
 * copy of the password in the database instead of the real login password.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputLayout emailLayout;
    private TextInputEditText emailInput;
    private MaterialButton sendButton;
    private CircularProgressIndicator progress;
    private View formGroup, sentGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        emailLayout = findViewById(R.id.emailLayout);
        emailInput = findViewById(R.id.emailInput);
        sendButton = findViewById(R.id.sendButton);
        progress = findViewById(R.id.progress);
        formGroup = findViewById(R.id.formGroup);
        sentGroup = findViewById(R.id.sentGroup);

        String prefill = getIntent().getStringExtra(RegisterActivity.EXTRA_EMAIL);
        if (prefill != null) emailInput.setText(prefill);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.backToLogin).setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendReset());
    }

    private void sendReset() {
        String email = Ui.text(emailInput).toLowerCase();
        emailLayout.setError(null);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_email_invalid));
            return;
        }
        Ui.hideKeyboard(this);
        setLoading(true);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    formGroup.setVisibility(View.GONE);
                    sentGroup.setVisibility(View.VISIBLE);
                    ((android.widget.TextView) findViewById(R.id.sentMessage))
                            .setText(getString(R.string.reset_sent_message, email));
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        emailLayout.setError(getString(R.string.error_no_account));
                    } else {
                        Ui.snack(this, e.getMessage() == null ? getString(R.string.error_generic) : e.getMessage());
                    }
                });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        sendButton.setEnabled(!loading);
        sendButton.setText(loading ? "" : getString(R.string.send_reset_link));
    }
}
