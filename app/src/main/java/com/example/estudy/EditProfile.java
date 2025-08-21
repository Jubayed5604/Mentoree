package com.example.estudy;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class EditProfile extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    // UI components
    private EditText editContactNumber, editEducation, editCurrentWorkplace, editSocialLinks, editHomeTown, editCurrentCity, editAboutMe;
    private Button saveProfileButton;
    private CheckBox skillProgramming, skillDataStructures, skillDatabase, skillWebDevelopment,
            skillMobileDevelopment, skillMachineLearning, skillNetworking, skillOperatingSystems;

    // Firebase references
    private DatabaseReference databaseReference;
    private FirebaseStorage storage;
    private StorageReference storageReference;

    // Member variables
    private EditProfileMemberClass editProfileMember;
    private String userEmail, userName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        initializeViews();

        // Retrieve user information passed from the previous activity
        Intent intent = getIntent();
        userEmail = intent.getStringExtra("USER_EMAIL");
        userName = intent.getStringExtra("Name");

        // Load user information and setup the save button
        retrieveUserInfo(userEmail);
        setupSaveButton(userEmail);
    }

    private void initializeViews() {
        // Initialize EditText fields
        editContactNumber = findViewById(R.id.editContactNumber);
        editEducation = findViewById(R.id.editEducation);
        editCurrentWorkplace = findViewById(R.id.editWorkplace);
        editSocialLinks = findViewById(R.id.editSocialLinks);
        editHomeTown = findViewById(R.id.editHomeTown);
        editCurrentCity = findViewById(R.id.editCurrentCity);
        editAboutMe = findViewById(R.id.editAboutMe);

        // Initialize buttons
        saveProfileButton = findViewById(R.id.saveProfileButton);

        // Initialize CheckBoxes for skills
        skillProgramming = findViewById(R.id.skillProgramming);
        skillDataStructures = findViewById(R.id.skillDataStructures);
        skillDatabase = findViewById(R.id.skillDatabase);
        skillWebDevelopment = findViewById(R.id.skillWebDevelopment);
        skillMobileDevelopment = findViewById(R.id.skillMobileDevelopment);
        skillMachineLearning = findViewById(R.id.skillMachineLearning);
        skillNetworking = findViewById(R.id.skillNetworking);
        skillOperatingSystems = findViewById(R.id.skillOperatingSystems);

        // Initialize Firebase storage and helper class
        storage = FirebaseStorage.getInstance();
        storageReference = storage.getReference();
        editProfileMember = new EditProfileMemberClass();
    }

    private void setupSaveButton(String userEmail) {
        saveProfileButton.setOnClickListener(v -> saveUserInfo(userEmail));
    }

    private void saveUserInfo(String userEmail) {
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        DatabaseReference skillRef = FirebaseDatabase.getInstance().getReference("SearchALL").child("Skill");

        // Gather user data
        Map<String, Object> userProfileData = collectUserProfileData();
        Map<String, String> selectedSkills = collectSelectedSkills();

        // Save user data to Firebase
        userRef.updateChildren(userProfileData).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                saveSkillsToFirebase(skillRef, selectedSkills, userEmail);
                Toast.makeText(EditProfile.this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                navigateToOwnProfile(userEmail);
            } else {
                Toast.makeText(EditProfile.this, "Failed to update profile: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Map<String, Object> collectUserProfileData() {
        user2 user = new user2(
                editContactNumber.getText().toString().trim(),
                editEducation.getText().toString().trim(),
                editCurrentWorkplace.getText().toString().trim(),
                editSocialLinks.getText().toString().trim(),
                editHomeTown.getText().toString().trim(),
                editCurrentCity.getText().toString().trim(),
                editAboutMe.getText().toString().trim()
        );

        Map<String, Object> userProfileData = new HashMap<>();
        userProfileData.put("Information", user);
        userProfileData.put("Skills", editProfileMember.getAllSkills());
        return userProfileData;
    }

    private Map<String, String> collectSelectedSkills() {
        Map<String, String> selectedSkills = new HashMap<>();

        if (skillProgramming.isChecked()) {
            editProfileMember.setSkill("Programming Language", "Programming Language (C, C++, Java, Python)");
        }
        if (skillDataStructures.isChecked()) {
            editProfileMember.setSkill("Data Structures and Algorithms", "Data Structures and Algorithms");
        }
        if (skillDatabase.isChecked()) {
            editProfileMember.setSkill("Database Management", "Database Management (SQL, Firebase)");
        }
        if (skillWebDevelopment.isChecked()) {
            editProfileMember.setSkill("Web Development", "Web Development (HTML, CSS, JavaScript)");
        }
        if (skillMobileDevelopment.isChecked()) {
            editProfileMember.setSkill("App Development", "App Development (Android, iOS)");
        }
        if (skillMachineLearning.isChecked()) {
            editProfileMember.setSkill("Machine Learning and AI", "Machine Learning and AI");
        }
        if (skillNetworking.isChecked()) {
            editProfileMember.setSkill("Computer Networks", "Computer Networks");
        }
        if (skillOperatingSystems.isChecked()) {
            editProfileMember.setSkill("Operating Systems", "Operating Systems");
        }

        return editProfileMember.getAllSkills();
    }

    private void saveSkillsToFirebase(DatabaseReference skillRef, Map<String, String> skills, String userEmail) {
        for (Map.Entry<String, String> skill : skills.entrySet()) {
            skillRef.child(skill.getKey()).child(encodeEmail(userEmail)).child("Email").setValue(encodeEmail(userEmail));
            skillRef.child(skill.getKey()).child(encodeEmail(userEmail)).child("skillName").setValue(skill.getKey());
            skillRef.child(skill.getKey()).child(encodeEmail(userEmail)).child("Name").setValue(userName);
        }
    }

    private void retrieveUserInfo(String userEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    populateUserFields(snapshot);
                    populateUserSkills(snapshot);
                } else {
                    Toast.makeText(EditProfile.this, "User information not found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfile.this, "Database error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateUserFields(DataSnapshot snapshot) {
        editContactNumber.setText(getData(snapshot, "contact"));
        editEducation.setText(getData(snapshot, "edu"));
        editCurrentWorkplace.setText(getData(snapshot, "workPlace"));
        editSocialLinks.setText(getData(snapshot, "social_links"));
        editHomeTown.setText(getData(snapshot, "homeTown"));
        editCurrentCity.setText(getData(snapshot, "current_city"));
        editAboutMe.setText(getData(snapshot, "about_me"));
    }

    private void populateUserSkills(DataSnapshot snapshot) {
        if (snapshot.child("Skills").exists()) {
            skillProgramming.setChecked(snapshot.child("Skills").hasChild("Programming Language"));
            skillDataStructures.setChecked(snapshot.child("Skills").hasChild("Data Structures and Algorithms"));
            skillDatabase.setChecked(snapshot.child("Skills").hasChild("Database Management"));
            skillWebDevelopment.setChecked(snapshot.child("Skills").hasChild("Web Development"));
            skillMobileDevelopment.setChecked(snapshot.child("Skills").hasChild("App Development"));
            skillMachineLearning.setChecked(snapshot.child("Skills").hasChild("Machine Learning and AI"));
            skillNetworking.setChecked(snapshot.child("Skills").hasChild("Computer Networks"));
            skillOperatingSystems.setChecked(snapshot.child("Skills").hasChild("Operating Systems"));
        }
    }

    private String getData(DataSnapshot snapshot, String field) {
        return snapshot.child("Information").child(field).getValue(String.class);
    }

    private void navigateToOwnProfile(String userEmail) {
        Intent intent = new Intent(EditProfile.this, OwnProfile.class);
        intent.putExtra("USER_EMAIL", userEmail);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
