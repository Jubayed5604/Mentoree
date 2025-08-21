package com.example.estudy;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.common.util.concurrent.ForwardingListeningExecutorService;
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

import android.os.Handler;

import android.os.Handler;

public class HomePage extends AppCompatActivity {
    private FirebaseStorage storage;
    private StorageReference storageReference;
    private DatabaseReference databaseReference;
    private List<PostModel> postList;
    private HomePostAdapter homePostAdapter;
    private String userEmail;
    private Handler refreshHandler;
    private static final int REFRESH_DELAY = 1;  // Delay for one-time refresh (e.g., 5 seconds)
    private boolean hasRefreshed = true;  // Flag to check if refresh has already happened
    ImageButton HomeProfilePictureButton;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home_page);

        HomeProfilePictureButton = findViewById(R.id.HomeProfilePictureButton);
        Intent intent = getIntent();
        userEmail = intent.getStringExtra("USER_EMAIL");
       // String encodedEmail = encodeEmail(userEmail);
        setProfileButton(userEmail);

        storage = FirebaseStorage.getInstance();
        postList = new ArrayList<>();

        homePostAdapter = new HomePostAdapter(postList, this, userEmail);

        RecyclerView recyclerView = findViewById(R.id.HomeRecyclerList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(homePostAdapter);

        loadPostsFromFirebase();  // Initial load of posts

        HomeProfilePictureButton.setOnClickListener(v -> {
            Intent profileIntent = new Intent(HomePage.this, OwnProfile.class);
            profileIntent.putExtra("USER_EMAIL", userEmail);
            startActivity(profileIntent);
        });

        setupNavigationButtons();

        // Set up a one-time refresh using a Handler if it hasn't refreshed before
        if (!hasRefreshed) {
            hasRefreshed = true;  // Set the flag to true so it only happens once
            refreshHandler = new Handler();
            refreshHandler.postDelayed(this::refreshPageWithUserEmail, REFRESH_DELAY);  // Schedule a one-time refresh
        }
    }

    private void loadPostsFromFirebase() {
        DatabaseReference postRef = FirebaseDatabase.getInstance().getReference("posts").child("Time");
        postRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                postList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PostModel post = snapshot.getValue(PostModel.class);
                    if (post != null) {
                        postList.add(0, post);
                    }
                }
                homePostAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase Error", "Failed to load posts: " + databaseError.getMessage());
                Toast.makeText(HomePage.this, "Failed to load posts", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupNavigationButtons() {
        ImageButton notificationButton = findViewById(R.id.HomeNotificationButton);
        notificationButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomePage.this, Notification.class);
            intent.putExtra("USER_EMAIL", userEmail);
            startActivity(intent);
        });

        ImageButton homeButton = findViewById(R.id.HomeHomeButton);
        homeButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomePage.this, HomePage.class);
            intent.putExtra("USER_EMAIL", userEmail);
            startActivity(intent);
        });

        ImageButton mentorsButton = findViewById(R.id.HomeMyMentorsButton);
        mentorsButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomePage.this, MentorList.class);
            intent.putExtra("USER_EMAIL", userEmail);
            startActivity(intent);
        });

        ImageButton myPostButton = findViewById(R.id.HomeMyPostButton);
        myPostButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomePage.this, PostPage.class);
            intent.putExtra("USER_EMAIL", userEmail);
            startActivity(intent);
        });

        ImageButton searchBar = findViewById(R.id.HomeSearchBar);
        searchBar.setOnClickListener(v -> {
            Intent intent = new Intent(HomePage.this, SearchPage.class);
            intent.putExtra("USER_EMAIL", userEmail);
            startActivity(intent);
        });
    }
    private void setProfileButton(String userEmail) {
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodeEmail(userEmail));
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String profilePicUrl = dataSnapshot.child("RegistrationPageInformation").child("profilePictureUrl").getValue(String.class);
                if (profilePicUrl != null) {
                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.defaultpic).into(HomeProfilePictureButton);
                } else {
                    HomeProfilePictureButton.setImageResource(R.drawable.defaultpic);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
            }
        });
    }
    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }

    // Method to refresh page by restarting the activity with userEmail passed in
    private void refreshPageWithUserEmail() {
        Intent refreshIntent = new Intent(HomePage.this, HomePage.class);
        refreshIntent.putExtra("USER_EMAIL", userEmail);
        finish(); // Finish the current instance of HomePage
        startActivity(refreshIntent); // Start a new instance with the same user email
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (refreshHandler != null && hasRefreshed ) {
            refreshHandler.removeCallbacksAndMessages(null);
            hasRefreshed = false;
        }
    }
}
