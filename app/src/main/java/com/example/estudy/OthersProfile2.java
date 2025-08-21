package com.example.estudy;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.squareup.picasso.Picasso;
import android.widget.Button;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

public class OthersProfile2 extends AppCompatActivity {
    private ImageView profilePicture, coverPhoto;
    public TextView pName;
    private TextView ViewContactNumber, ViewEducation, ViewWorkPlace, ViewSocialLinks, ViewHomeTown, ViewCurrentCity, ViewSkills, ViewAboutMe;
    private DatabaseReference databaseReference;
    private FirebaseStorage storage;
    private ImageButton myPostButton, homeButton, ProfileProfilePictureButton, ProfileMyMentorsButton, ProfileSearchBar, chat;
    private ImageButton followButton;
    private List<PostModel> postList;
    private OwnProfileAdapter ownProfileAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_others_profile2);

        // Initialize views
        profilePicture = findViewById(R.id.profilePicture);
        coverPhoto = findViewById(R.id.coverPhoto);
        pName = findViewById(R.id.profileName);
        followButton = findViewById(R.id.followButton); // Assuming it's a Button, not ImageButton
        ViewContactNumber = findViewById(R.id.ViewContactNumber);
        ViewEducation = findViewById(R.id.ViewEducation);
        ViewWorkPlace = findViewById(R.id.ViewWorkPlace);
        ViewSocialLinks = findViewById(R.id.ViewSocialLinks);
        ViewHomeTown = findViewById(R.id.ViewHomeTown);
        ViewCurrentCity = findViewById(R.id.ViewCurrentCity);
        ViewSkills = findViewById(R.id.ViewSkills);
        ViewAboutMe = findViewById(R.id.ViewAboutMe);
        ProfileProfilePictureButton = findViewById(R.id.ProfileProfilePictureButton);
        ProfileMyMentorsButton = findViewById(R.id.ProfileMyMentorsButton);
        ProfileSearchBar = findViewById(R.id.ProfileSearchBar);
        chat = findViewById(R.id.Chat);

        postList = new ArrayList<>();
        ownProfileAdapter = new OwnProfileAdapter(postList, this);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(ownProfileAdapter);

        // Initialize Firebase storage and reference
        storage = FirebaseStorage.getInstance();

        // Retrieve user data from intent
        Intent intent = getIntent();
        String OwnEmail = intent.getStringExtra("OwnEmail");
        String SearchingEmail = intent.getStringExtra("SearchingEmail");
        loadPostsFromFirebase(SearchingEmail);

        // Load the profile images and user information
        loadProfileImages(SearchingEmail);
        retrieveUserInfo(SearchingEmail);
        loadProfileProfileImages(OwnEmail);

        // Set drawable (star icon) to the left of the followButton


        // Set up button listeners
        followButton.setOnClickListener(v -> {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(SearchingEmail));
            userRef.child("RegistrationPageInformation").child("name").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        String name = dataSnapshot.getValue(String.class);

                        // Check if name is not null or empty
                        if (name != null && !name.isEmpty()) {
                            FirebaseDatabase database = FirebaseDatabase.getInstance();
                            DatabaseReference mentorRef = database.getReference("Mentors")
                                    .child(encodeEmail(OwnEmail))
                                    .child(name)
                                    .child(encodeEmail(SearchingEmail));

                            // Remove Name and Email in the database
                            mentorRef.child("Name").removeValue().addOnCompleteListener(task -> {
                                if (!task.isSuccessful()) {
                                    Toast.makeText(OthersProfile2.this, "Failed to delete name: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });

                            mentorRef.child("Email").removeValue().addOnCompleteListener(task -> {
                                if (!task.isSuccessful()) {
                                    Toast.makeText(OthersProfile2.this, "Failed to delete email: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });

                            // Proceed to the next screen
                            Intent intent1 = new Intent(OthersProfile2.this, OthersProfile.class);
                            intent1.putExtra("OwnEmail", OwnEmail);
                            intent1.putExtra("SearchingEmail", SearchingEmail);
                            startActivity(intent1);
                        } else {
                            Toast.makeText(OthersProfile2.this, "Name not found.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(OthersProfile2.this, "User not found in the database.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(OthersProfile2.this, "Failed to load name: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });


        ProfileProfilePictureButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OthersProfile2.this, OwnProfile.class);
            intent1.putExtra("USER_EMAIL", OwnEmail);
            startActivity(intent1);
        });

        ProfileMyMentorsButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OthersProfile2.this, MentorList.class);
            intent1.putExtra("USER_EMAIL", OwnEmail);
            startActivity(intent1);
        });

        ProfileSearchBar.setOnClickListener(v -> {
            Intent intent1 = new Intent(OthersProfile2.this, SearchPage.class);
            intent1.putExtra("USER_EMAIL", OwnEmail);
            startActivity(intent1);
        });

        myPostButton = findViewById(R.id.ProfileMyPostButton);
        myPostButton.setOnClickListener(v -> {
            Intent intent2 = new Intent(OthersProfile2.this, PostPage.class);
            intent2.putExtra("USER_EMAIL", OwnEmail);
            startActivity(intent2);
        });

        homeButton = findViewById(R.id.ProfileHomeButton);
        homeButton.setOnClickListener(v -> {
            Intent intent1 = new Intent(OthersProfile2.this, HomePage.class);
            intent1.putExtra("USER_EMAIL", OwnEmail);
            startActivity(intent1);
        });
        chat.setOnClickListener(v -> {
            // Log the email data to ensure they are correct
            Log.d("OthersProfile2", "OwnEmail: " + OwnEmail + ", SearchingEmail: " + SearchingEmail);

            if (OwnEmail != null && SearchingEmail != null) {
                Intent intent1 = new Intent(OthersProfile2.this, ChatBox.class);
                intent1.putExtra("OwnEmail", OwnEmail);
                intent1.putExtra("SearchingEmail", SearchingEmail);
                startActivity(intent1);
            } else {
                Toast.makeText(OthersProfile2.this, "Email information is missing", Toast.LENGTH_SHORT).show();
            }
        });


    }

    private void loadProfileImages(String SearchingEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(SearchingEmail));
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String profilePicUrl = dataSnapshot.child("RegistrationPageInformation").child("profilePictureUrl").getValue(String.class);
                String coverPicUrl = dataSnapshot.child("RegistrationPageInformation").child("coverPhotoUrl").getValue(String.class);

                if (profilePicUrl != null) {
                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.defaultpic).into(profilePicture);
                }
                if (coverPicUrl != null) {
                    Picasso.get().load(coverPicUrl).placeholder(R.drawable.coverphoto).into(coverPhoto);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
            }
        });
    }
    private void loadProfileProfileImages(String OwnEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(OwnEmail));

        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                ImageLoader imageLoader = new ImageLoader();
                String profilePicUrl = dataSnapshot.child("RegistrationPageInformation").child("profilePictureUrl").getValue(String.class);
                ImageView profileImageView = findViewById(R.id.ProfileProfilePictureButton);
                imageLoader.loadImageIntoImageView(profilePicUrl, profileImageView, 100, 120, R.drawable.defaultpic);
                if (profilePicUrl != null) {
                    ImageView imageView = findViewById(R.id.ProfileProfilePictureButton);
                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.defaultpic).into(imageView);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                // Handle possible errors.
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
            }
        });
    }

    private void retrieveUserInfo(String SearchingEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(SearchingEmail));
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {

                    String name = dataSnapshot.child("RegistrationPageInformation").child("name").getValue(String.class);
                    if (name != null && !name.isEmpty()) {
                        pName.setText(name);
                    }

                    String contactNon = dataSnapshot.child("Information").child("contact").getValue(String.class);
                    if (contactNon != null && !contactNon.isEmpty()) {
                        ViewContactNumber.setText(contactNon);
                    }

                    String education = dataSnapshot.child("Information").child("edu").getValue(String.class);
                    if (education != null && !education.isEmpty()) {
                        ViewEducation.setText(education);
                    }

                    String currentWorkplace = dataSnapshot.child("Information").child("workPlace").getValue(String.class);
                    if (currentWorkplace != null && !currentWorkplace.isEmpty()) {
                        ViewWorkPlace.setText(currentWorkplace);
                    }

                    String socialLinks = dataSnapshot.child("Information").child("social_links").getValue(String.class);
                    if (socialLinks != null && !socialLinks.isEmpty()) {
                        ViewSocialLinks.setText(socialLinks);
                    }

                    String homeTown = dataSnapshot.child("Information").child("homeTown").getValue(String.class);
                    if (homeTown != null && !homeTown.isEmpty()) {
                        ViewHomeTown.setText(homeTown);
                    }

                    String currentCity = dataSnapshot.child("Information").child("current_city").getValue(String.class);
                    if (currentCity != null && !currentCity.isEmpty()) {
                        ViewCurrentCity.setText(currentCity);
                    }
//
                    String aboutMe = dataSnapshot.child("Information").child("about_me").getValue(String.class);
                    if (aboutMe != null && !aboutMe.isEmpty()) {
                        ViewAboutMe.setText(aboutMe);
                    }
                    //New
                    List<String> skills = new ArrayList<>();
                    DataSnapshot skillsSnapshot = dataSnapshot.child("Skills");
                    for (DataSnapshot skillSnapshot : skillsSnapshot.getChildren()) {
                        String skill = skillSnapshot.getValue(String.class);
                        if (skill != null) {
                            skills.add(skill);
                        }
                    }
                    ViewSkills.setText(skills.isEmpty() ? "No skills listed." : String.join(", ", skills));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(OthersProfile2.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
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
                   // post.setOwnEMail(userEmail);
                    if (post != null) {
                        Log.d("Post Data", "Post: " + post.getText() + ", Timestamp: " + post.getTimestamp());
                        postList.add(0, post);  // Adds each post to the start of the list
                    } else {
                        Log.d("Post Data", "Post is null at key: " + snapshot.getKey());
                    }
                }
                ownProfileAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase Error", "Failed to load posts: " + databaseError.getMessage());
                Toast.makeText(OthersProfile2.this, "Failed to load posts", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
