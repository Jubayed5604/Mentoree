package com.example.estudy;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.time.LocalTime;
import java.util.Objects;

public class LoginActivity extends AppCompatActivity {

    private Button loginButton, signupButton;
    private EditText usernameEditText, passwordEditText;
    private ProgressBar progressBar;
    private TextView loginText, forgotPassword;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private DatabaseReference locationRef;
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        setTitle("Log In Activity");

        // Initialize views
        initializeViews();

        // Set login greeting based on time of day
        setLoginGreeting();

        // Initialize Firebase Database reference for location
        locationRef = FirebaseDatabase.getInstance().getReference("Location");

        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Password visibility toggle
        setupPasswordVisibilityToggle();

        // Forgot password functionality
        forgotPassword.setOnClickListener(v -> openForgotPasswordPage());

        // Login button functionality
        loginButton.setOnClickListener(v -> handleLogin());

        // Sign up button functionality
        signupButton.setOnClickListener(v -> openRegistrationPage());
    }

    // Initialize views
    private void initializeViews() {
        passwordEditText = findViewById(R.id.password);
        usernameEditText = findViewById(R.id.username);
        loginButton = findViewById(R.id.LoginButton);
        signupButton = findViewById(R.id.SignUpButton);
        progressBar = findViewById(R.id.progressbar);
        loginText = findViewById(R.id.loginText);
        forgotPassword = findViewById(R.id.forgot_password);
    }

    // Set login greeting based on the time of day
    private void setLoginGreeting() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            LocalTime localTime = LocalTime.now();
            int hour = localTime.getHour();
            if (hour < 12 && hour >= 4) {
                loginText.setText("Good Morning!");
            } else if (hour >= 12 && hour < 15) {
                loginText.setText("Good Noon!");
            } else if (hour >= 18 && hour < 22) {
                loginText.setText("Good Evening!");
            } else if (hour < 18 && hour >= 15) {
                loginText.setText("Good Afternoon!");
            } else {
                loginText.setText("Go to Sleep!");
            }
        }
    }

    // Setup password visibility toggle
    private void setupPasswordVisibilityToggle() {
        passwordEditText.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                final int DRAWABLE_RIGHT = 2;
                if (event.getRawX() >= (passwordEditText.getRight() - passwordEditText.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width())) {
                    togglePasswordVisibility();
                    return true;
                }
            }
            return false;
        });
    }

    // Toggle password visibility
    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            passwordEditText.setTransformationMethod(PasswordTransformationMethod.getInstance());
            isPasswordVisible = false;
        } else {
            passwordEditText.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            isPasswordVisible = true;
        }
    }

    // Handle login process
    private void handleLogin() {
        if (validateUsername() && validatePassword()) {
            checkUserCredentials();
        } else {
            Toast.makeText(LoginActivity.this, "Please fix the errors", Toast.LENGTH_SHORT).show();
        }
    }

    // Validate username input
    private boolean validateUsername() {
        String val = usernameEditText.getText().toString().trim();
        if (val.isEmpty()) {
            usernameEditText.setError("Username/Email cannot be empty");
            return false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(val).matches() || !val.endsWith("@gmail.com")) {
            usernameEditText.setError("Enter a valid Gmail address");
            return false;
        }
        usernameEditText.setError(null);
        return true;
    }

    // Validate password input
    private boolean validatePassword() {
        String val = passwordEditText.getText().toString().trim();
        if (val.isEmpty()) {
            passwordEditText.setError("Password cannot be empty");
            return false;
        }
        passwordEditText.setError(null);
        return true;
    }

    // Check user credentials in the Firebase database
    private void checkUserCredentials() {
        String userUserName = usernameEditText.getText().toString().trim();
        String userPassword = passwordEditText.getText().toString().trim();
        String encodedUserName = encodeEmail(userUserName);

        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users").child(encodedUserName).child("RegistrationPageInformation");
        progressBar.setVisibility(View.VISIBLE);

        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    String passwordFromDB = snapshot.child("password").getValue(String.class);
                    String name = snapshot.child("name").getValue(String.class);
                    if (Objects.equals(passwordFromDB, userPassword)) {
                        handleLocationUpdate(userUserName);
                        Toast.makeText(LoginActivity.this, "Welcome " + name, Toast.LENGTH_SHORT).show();
                        openHomePage(userUserName);
                    } else {
                        Toast.makeText(LoginActivity.this, "Incorrect password", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    usernameEditText.setError("User does not exist");
                    usernameEditText.requestFocus();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(LoginActivity.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Encode email to use as a database key
    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }

    // Handle location update
    private void handleLocationUpdate(String userUserName) {
        if (ActivityCompat.checkSelfPermission(LoginActivity.this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            LocationRequest locationRequest = LocationRequest.create()
                    .setInterval(10000)
                    .setFastestInterval(5000)
                    .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(LocationResult locationResult) {
                    if (locationResult == null) {
                        Toast.makeText(LoginActivity.this, "Location not found", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    for (Location location : locationResult.getLocations()) {
                        if (location != null) {
                            updateLocationInFirebase(userUserName, location);
                        }
                    }
                }
            };

            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        } else {
            ActivityCompat.requestPermissions(LoginActivity.this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 44);
        }
    }

    // Update location in Firebase
    private void updateLocationInFirebase(String userUserName, Location location) {
        String latitudeStr = String.valueOf(location.getLatitude()).trim();
        String longitudeStr = String.valueOf(location.getLongitude()).trim();

        locationRef.child(encodeEmail(userUserName)).child("Latitude").setValue(latitudeStr);
        locationRef.child(encodeEmail(userUserName)).child("Longitude").setValue(longitudeStr);
    }

    // Open HomePage activity
    private void openHomePage(String userUserName) {
        Intent intent = new Intent(LoginActivity.this, HomePage.class);
        intent.putExtra("USER_EMAIL", userUserName);
        startActivity(intent);
    }

    // Open forgot password page
    private void openForgotPasswordPage() {
        Intent intent = new Intent(LoginActivity.this, forgot_pass.class);
        startActivity(intent);
    }

    // Open registration page
    private void openRegistrationPage() {
        Intent intent = new Intent(LoginActivity.this, registrationPage.class);
        startActivity(intent);
    }

    // Handle back press
    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setMessage("Are you sure you want to exit?")
                .setCancelable(false)
                .setPositiveButton("Yes", (dialog, id) -> finishAffinity())
                .setNegativeButton("No", null)
                .show();
    }
}
