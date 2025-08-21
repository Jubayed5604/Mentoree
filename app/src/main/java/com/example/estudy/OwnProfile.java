package com.example.estudy;

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OwnProfile extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private boolean isProfilePicture = true;
    private ImageView profilePicture, coverPhoto;
    private Uri imageUri;
    public TextView pName;
    private ImageView logout;

    // Firebase references
    private FirebaseStorage storage;
    private StorageReference storageReference;
    private DatabaseReference databaseReference;
    private ImageButton myPostButton, homeButton, ProfileProfilePictureButton, ProfileMyMentorsButton, ProfileSearchBar, EditProfileDetails;
    private TextView ViewContactNumber, ViewEducation, ViewWorkPlace, ViewSocialLinks, ViewHomeTown, ViewCurrentCity, ViewSkills, ViewAboutMe;

    private List<PostModel> postList;
    private OwnProfileAdapter ownProfileAdapter;
    private String userEmail,name;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_own_profile);

        // Initialize Firebase
        storage = FirebaseStorage.getInstance();
        storageReference = storage.getReference();

        // Initialize views
        profilePicture = findViewById(R.id.profilePicture);
        coverPhoto = findViewById(R.id.coverPhoto);
        pName = findViewById(R.id.profileName);
        logout = findViewById(R.id.LogOutButton);
        ViewContactNumber = findViewById(R.id.ViewContactNumber);
        ViewEducation = findViewById(R.id.ViewEducation);
        ViewWorkPlace = findViewById(R.id.ViewWorkPlace);
        ViewSocialLinks = findViewById(R.id.ViewSocialLinks);
        ViewHomeTown = findViewById(R.id.ViewHomeTown);
        ViewCurrentCity = findViewById(R.id.ViewCurrentCity);
        ViewSkills = findViewById(R.id.ViewSkills);
        ViewAboutMe = findViewById(R.id.ViewAboutMe);
        EditProfileDetails = findViewById(R.id.EditProfileDetails);
        ProfileProfilePictureButton = findViewById(R.id.ProfileProfilePictureButton);
        ProfileMyMentorsButton = findViewById(R.id.ProfileMyMentorsButton);
        ProfileSearchBar = findViewById(R.id.ProfileSearchBar);



        // Initialize RecyclerView
        postList = new ArrayList<>();
        ownProfileAdapter = new OwnProfileAdapter(postList, this);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(ownProfileAdapter);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Uploading...");
        progressDialog.setCancelable(false);

        // Get user email from intent
        Intent intent = getIntent();
        userEmail = intent.getStringExtra("USER_EMAIL");
        if (userEmail == null) {
            Log.e("OwnProfile", "User email is null");
            Toast.makeText(this, "Error: User email is missing", Toast.LENGTH_SHORT).show();
            finish();
            return; // Exit if userEmail is null
        }

        // Load user data
        setProfileCoverPhoto(userEmail);
        setProfileButton(userEmail);
        retrieveUserInfo(userEmail);
        loadPostsFromFirebase(userEmail);

        // Set up button click listeners
        setupButtonListeners();
    }

    private void setupButtonListeners() {
        EditProfileDetails.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, EditProfile.class);
            intent1.putExtra("USER_EMAIL", userEmail);
            intent1.putExtra("Name",name);
            startActivity(intent1);
        });

        ProfileProfilePictureButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, OwnProfile.class);
            intent1.putExtra("USER_EMAIL", userEmail);
            startActivity(intent1);
        });

        ProfileMyMentorsButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, MentorList.class);
            intent1.putExtra("USER_EMAIL", userEmail);
            startActivity(intent1);
        });

        ProfileSearchBar.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, SearchPage.class);
            intent1.putExtra("USER_EMAIL", userEmail);
            startActivity(intent1);
        });

        profilePicture.setOnClickListener(v -> {
            isProfilePicture = true;
            openImagePicker();
        });

        logout.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, LoginActivity.class);
            startActivity(intent1);
            finish();
        });

        coverPhoto.setOnClickListener(v -> {
            isProfilePicture = false;
            openImagePicker();
        });

        myPostButton = findViewById(R.id.ProfileMyPostButton);
        myPostButton.setOnClickListener(v -> {
            Intent intent2 = new Intent(OwnProfile.this, PostPage.class);
            intent2.putExtra("USER_EMAIL", userEmail);
            startActivity(intent2);
        });

        homeButton = findViewById(R.id.ProfileHomeButton);
        homeButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OwnProfile.this, HomePage.class);
            intent1.putExtra("USER_EMAIL", userEmail);
            startActivity(intent1);
        });
    }


    private void setProfileCoverPhoto(String userEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String profilePicUrl = dataSnapshot.child("RegistrationPageInformation").child("profilePictureUrl").getValue(String.class);
                String coverPicUrl = dataSnapshot.child("RegistrationPageInformation").child("coverPhotoUrl").getValue(String.class);

                if (profilePicUrl != null) {
                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.defaultpic).into(profilePicture);
                } else {
                    profilePicture.setImageResource(R.drawable.defaultpic);
                }

                if (coverPicUrl != null) {
                    Picasso.get().load(coverPicUrl).placeholder(R.drawable.coverphoto).into(coverPhoto);
                } else {
                    coverPhoto.setImageResource(R.drawable.coverphoto);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
            }
        });
    }


    private void loadPostsFromFirebase(String userEmail) {
        DatabaseReference postRef = FirebaseDatabase.getInstance().getReference("posts").child("Email").child(encodeEmail(userEmail));
        postRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                postList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PostModel post = snapshot.getValue(PostModel.class);
                    //post.setOwnEMail(userEmail);
                    if (post != null) {
                        Log.d("Post Data", "Post: " + post.getText() + ", Timestamp: " + post.getTimestamp());
                        postList.add(0, post);
                    } else {
                        Log.d("Post Data", "Post is null at key: " + snapshot.getKey());
                    }
                }
                ownProfileAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase Error", "Failed to load posts: " + databaseError.getMessage());
                Toast.makeText(OwnProfile.this, "Failed to load posts", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setProfileButton(String userEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String profilePicUrl = dataSnapshot.child("RegistrationPageInformation").child("profilePictureUrl").getValue(String.class);
                if (profilePicUrl != null) {
                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.defaultpic).into(ProfileProfilePictureButton);
                } else {
                    ProfileProfilePictureButton.setImageResource(R.drawable.defaultpic);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
            }
        });
    }

    private void openImagePicker() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(Intent.createChooser(intent, "Select Picture"), PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();
            if (imageUri != null) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                    if (isProfilePicture) {
                        profilePicture.setImageBitmap(bitmap);
                        uploadImageToFirebase("profilePicture");
                    } else {
                        coverPhoto.setImageBitmap(bitmap);
                        uploadImageToFirebase("coverPhoto");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(OwnProfile.this, "Failed to set image", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Image URI is null", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Image selection failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadImageToFirebase(String imageType) {
        if (imageUri != null) {
            // Show the progress dialog when upload starts
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("Uploading...");
            progressDialog.setCancelable(false);
            progressDialog.show();

            final StorageReference fileReference = storageReference.child("Users")
                    .child(encodeEmail(userEmail)).child(UUID.randomUUID().toString());

            fileReference.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> {
                        fileReference.getDownloadUrl().addOnSuccessListener(uri -> {
                            String imageUrl = uri.toString();
                            Log.d("Image Upload", "Uploaded image URL: " + imageUrl);
                            saveImageUrlToDatabase(imageType, imageUrl);

                            // Dismiss the progress dialog on success
                            progressDialog.dismiss();
                            Toast.makeText(OwnProfile.this, "Upload successful", Toast.LENGTH_SHORT).show();

                            // After upload, recreate the activity to reflect the changes
                            reloadPage();
                        });
                    })
                    .addOnFailureListener(e -> {
                        // Dismiss the progress dialog on failure
                        progressDialog.dismiss();
                        Log.e("Upload Error", "Failed to upload image: " + e.getMessage());
                        Toast.makeText(OwnProfile.this, "Upload failed", Toast.LENGTH_SHORT).show();
                    });
        } else {
            Toast.makeText(this, "Image URI is null", Toast.LENGTH_SHORT).show();
        }
    }

        private void reloadPage() {
            // Recreate the activity to reload the page and show updated profile info
            Intent intent = getIntent();
            finish(); // Finish the current activity
            startActivity(intent); // Start the activity again
        }



        private void saveImageUrlToDatabase(String imageType, String imageUrl) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail)).child("RegistrationPageInformation");
        databaseReference.child(imageType + "Url").setValue(imageUrl).addOnSuccessListener(aVoid -> {
            Log.d("Database", "Image URL saved successfully: " + imageUrl);
        }).addOnFailureListener(e -> {
            Log.e("Database Error", "Failed to save image URL: " + e.getMessage());
        });
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
    private void retrieveUserInfo(String userEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    name = dataSnapshot.child("RegistrationPageInformation").child("name").getValue(String.class);
                    if (name != null) pName.setText(name);

                    String contactNon = dataSnapshot.child("Information").child("contact").getValue(String.class);
                    if (contactNon != null && !contactNon.isEmpty()) ViewContactNumber.setText(contactNon);

                    String education = dataSnapshot.child("Information").child("edu").getValue(String.class);
                    if (education != null && !education.isEmpty()) ViewEducation.setText(education);

                    String currentWorkplace = dataSnapshot.child("Information").child("workPlace").getValue(String.class);
                    if (currentWorkplace != null && !currentWorkplace.isEmpty()) ViewWorkPlace.setText(currentWorkplace);

                    String socialLinks = dataSnapshot.child("Information").child("social_links").getValue(String.class);
                    if (socialLinks != null && !socialLinks.isEmpty()) ViewSocialLinks.setText(socialLinks);

                    String homeTown = dataSnapshot.child("Information").child("homeTown").getValue(String.class);
                    if (homeTown != null && !homeTown.isEmpty()) ViewHomeTown.setText(homeTown);

                    String currentCity = dataSnapshot.child("Information").child("current_city").getValue(String.class);
                    if (currentCity != null && !currentCity.isEmpty()) ViewCurrentCity.setText(currentCity);

                    String aboutMe = dataSnapshot.child("Information").child("about_me").getValue(String.class);
                    if (aboutMe != null && !aboutMe.isEmpty()) ViewAboutMe.setText(aboutMe);

                    // Retrieve and display skills
                    List<String> skills = new ArrayList<>();
                    for (DataSnapshot skillSnapshot : dataSnapshot.child("Skills").getChildren()) {
                        String skill = skillSnapshot.getValue(String.class);
                        if (skill != null) {
                            skills.add(skill);
                        }
                    }
                    String skillsString = String.join(", ", skills);
                    if (skillsString != null && !skillsString.isEmpty()) {
                        ViewSkills.setText(skillsString);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(OwnProfile.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

}



