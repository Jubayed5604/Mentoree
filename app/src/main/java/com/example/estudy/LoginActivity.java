package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.FirebaseNetworkException;

import java.util.Calendar;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText emailInput, passwordInput;
    private MaterialButton loginButton;
    private CircularProgressIndicator progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Session.isSignedIn(this)) {
            openHome();
            return;
        }
        setContentView(R.layout.activity_login);

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        progress = findViewById(R.id.progress);
        TextView greeting = findViewById(R.id.greeting);
        greeting.setText(greeting());

        String prefill = getIntent().getStringExtra(RegisterActivity.EXTRA_EMAIL);
        if (prefill != null) emailInput.setText(prefill);

        loginButton.setOnClickListener(v -> attemptLogin());
        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
        findViewById(R.id.forgotPassword).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)
                        .putExtra(RegisterActivity.EXTRA_EMAIL, Ui.text(emailInput))));
        findViewById(R.id.signUpButton).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAffinity();
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String prefill = intent.getStringExtra(RegisterActivity.EXTRA_EMAIL);
        if (prefill != null && emailInput != null) {
            emailInput.setText(prefill);
            passwordInput.setText("");
            passwordInput.requestFocus();
        }
    }

    private String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) return getString(R.string.greeting_morning);
        if (hour >= 12 && hour < 17) return getString(R.string.greeting_afternoon);
        if (hour >= 17 && hour < 22) return getString(R.string.greeting_evening);
        return getString(R.string.greeting_night);
    }

    private void attemptLogin() {
        String email = Ui.text(emailInput);
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        emailLayout.setError(null);
        passwordLayout.setError(null);

        boolean ok = true;
        if (email.isEmpty()) {
            emailLayout.setError(getString(R.string.error_email_required));
            ok = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.error_password_required));
            ok = false;
        }
        if (!ok) return;

        Ui.hideKeyboard(this);
        setLoading(true);
        // Passwords are checked by Firebase Authentication, not by reading them from the database.
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> onSignedIn(email))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        emailLayout.setError(getString(R.string.error_no_account));
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        passwordLayout.setError(getString(R.string.error_wrong_password));
                    } else if (e instanceof FirebaseNetworkException) {
                        Ui.snack(this, getString(R.string.error_network));
                    } else {
                        Ui.snack(this, e.getMessage() == null ? getString(R.string.error_generic) : e.getMessage());
                    }
                });
    }

    private void onSignedIn(String typedEmail) {
        // Profiles are stored under the email exactly as it was typed at sign-up. Try that first,
        // then the lower-case form that Firebase Authentication uses.
        Db.account(typedEmail).get().addOnCompleteListener(first -> {
            if (first.isSuccessful() && first.getResult() != null && first.getResult().exists()) {
                finishSignIn(typedEmail, first.getResult().child("name").getValue(String.class));
                return;
            }
            String lower = typedEmail.toLowerCase();
            Db.account(lower).get().addOnCompleteListener(second -> {
                String name = second.isSuccessful() && second.getResult() != null
                        ? second.getResult().child("name").getValue(String.class) : null;
                finishSignIn(lower, name);
            });
        });
    }

    private void finishSignIn(String email, String name) {
        // Older versions stored the password in plain text in the database; remove it.
        Db.account(email).child("password").removeValue();
        Session.start(this, email, name);
        if (name != null) Ui.toast(this, getString(R.string.welcome_back, name));
        openHome();
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
        loginButton.setText(loading ? "" : getString(R.string.log_in));
    }
}
