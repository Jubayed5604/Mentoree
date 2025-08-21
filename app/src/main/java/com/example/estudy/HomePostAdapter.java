package com.example.estudy;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;

import java.util.HashMap;
import java.util.List;

public class HomePostAdapter extends RecyclerView.Adapter<HomePostAdapter.PostViewHolder> {
    private List<PostModel> postList;
    private final Context context;
    private String currentUserEmail;
    private String ownEmail, userProfileUrl;
    private FirebaseStorage storage;
    private StorageReference storageReference;
    private DatabaseReference databaseReference;
    private String mentorName, mentorEmail, generalName;

    public HomePostAdapter(List<PostModel> postList, Context context, String ownEmail) {
        this.postList = postList;
        this.context = context;
        this.ownEmail = ownEmail;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.home_page_item_row, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        PostModel post = postList.get(position);

        // Set post text and user name
        holder.postText.setText(post.getText() != null ? post.getText() : "No content");
        holder.usersName.setText(post.getName() != null ? post.getName() : "Unknown User");

        // Load profile image for each post individually
        loadUserProfileImage(holder, post.getUserEmail());

        // Set timestamp
        holder.timestamp.setText(post.getTimestamp() > 0 ? getRelativeTime(post.getTimestamp()) : "No date available");

        // Load post image if available
        if (post.getImageUrl() != null) {
            holder.postImage.setVisibility(View.VISIBLE);
            Glide.with(context).load(post.getImageUrl()).into(holder.postImage);
        } else {
            holder.postImage.setVisibility(View.GONE);
        }

        // Handle PDF link if available
        handlePdfLink(holder, post.getPdfUrl());

        // Set onClickListener to navigate to profile
        holder.postToProfile.setOnClickListener(v -> navigateToProfile(post.getUserEmail()));


        // Set up the comment button click listener with debug logs

    }
    private void handlePdfLink(PostViewHolder holder, String pdfUrl) {
        if (pdfUrl != null) {
            holder.pdfLinkTextView.setVisibility(View.VISIBLE);
            holder.pdfLinkTextView.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl));
                context.startActivity(intent);
            });
        } else {
            holder.pdfLinkTextView.setVisibility(View.GONE);
        }
    }

    private void loadUserProfileImage(PostViewHolder holder, String userEmail) {
        if (userEmail == null || userEmail.isEmpty()) {
            holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(encodeEmail(userEmail))
                .child("RegistrationPageInformation")
                .child("profilePictureUrl");

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                String profileUrl = dataSnapshot.getValue(String.class);
                if (profileUrl != null && !profileUrl.isEmpty()) {
                    Picasso.get().load(profileUrl)
                            .placeholder(R.drawable.defaultpic)
                            .error(R.drawable.defaultpic)
                            .resize(100, 120)
                            .into(holder.usersProfileImage);
                } else {
                    holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
            }
        });

        if (userProfileUrl != null && !userProfileUrl.isEmpty()) {
            Picasso.get().load(userProfileUrl)
                    .placeholder(R.drawable.defaultpic)
                    .error(R.drawable.defaultpic)
                    .resize(100, 120)
                    .into(holder.usersProfileImage);
        } else if (userEmail != null && !userEmail.isEmpty()) {
            // Fallback: retrieve profile image from database
            DatabaseReference databaseReference = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(encodeEmail(userEmail))
                    .child("RegistrationPageInformation");

            databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    String fetchedProfileUrl = dataSnapshot.child("profilePictureUrl").getValue(String.class);
                    if (fetchedProfileUrl != null && !fetchedProfileUrl.isEmpty()) {
                        Picasso.get().load(fetchedProfileUrl)
                                .placeholder(R.drawable.defaultpic)
                                .error(R.drawable.defaultpic)
                                .resize(100, 120)
                                .into(holder.usersProfileImage);
                    } else {
                        holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
                }
            });
        } else {
            holder.usersProfileImage.setImageResource(R.drawable.defaultpic);
        }
    }
    private void navigateToProfile(String otherEmail) {
        if (otherEmail != null && ownEmail != null) {
            // Query to get the mentor's name from Firebase
            DatabaseReference userRef = FirebaseDatabase.getInstance()
                    .getReference("Users")
                    .child(encodeEmail(otherEmail))
                    .child("RegistrationPageInformation");  // Referring to the specific user's registration information

            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    generalName = dataSnapshot.child("name").getValue(String.class).trim();
                }
                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.e("DatabaseError", "Error loading mentor data: " + databaseError.getMessage());
                }
            });

        } else {
            Log.d("EmailCheck", "One of the emails is null.");
        }
        if (generalName != null) {
            // Create the reference to the specific mentor's data in the database
            DatabaseReference userRef2 = FirebaseDatabase.getInstance()
                    .getReference("Mentors")
                    .child(encodeEmail(ownEmail))
                    .child(generalName)
                    .child(encodeEmail(otherEmail));

            // Add a listener to fetch data
            userRef2.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    // Fetch the mentor's name from the database
                    mentorName = dataSnapshot.child("Name").getValue(String.class);
                    if (mentorName != null) {
                        mentorName = mentorName.trim();
                        Intent intent = new Intent(context, OthersProfile2.class);
                        intent.putExtra("OwnEmail", ownEmail);
                        intent.putExtra("SearchingEmail", otherEmail);
                        context.startActivity(intent);

                        Log.d("MentorName", "Mentor Name: " + mentorName);
                    }
                    else if(!ownEmail.equals(otherEmail)) {
                        Intent intent = new Intent(context,OthersProfile.class);
                        intent.putExtra("OwnEmail", ownEmail);
                        intent.putExtra("SearchingEmail", otherEmail);
                        context.startActivity(intent);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    // Handle any errors that occur during the database query
                    Log.e("DatabaseError", "Error fetching mentor data: " + databaseError.getMessage());
                }
            });
        }
        if (ownEmail.equals(otherEmail)) {
            Intent intent = new Intent(context,OwnProfile.class);
            intent.putExtra("USER_EMAIL", ownEmail);
            context.startActivity(intent);
        }

    }

    @Override
    public int getItemCount() {
        return postList.size();
    }
    private String getRelativeTime(long timestamp) {
        long now = System.currentTimeMillis();
        long difference = now - timestamp;

        long seconds = difference / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        long months = days / 30;
        long years = days / 365;

        if (seconds < 60) return "just now";
        if (minutes < 60) return minutes + " minutes ago";
        if (hours < 24) return hours + " hours ago";
        if (days < 30) return days + " days ago";
        if (months < 12) return months + " months ago";
        return years + " years ago";
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updatePostList(List<PostModel> newPostList) {
        this.postList = newPostList;
        notifyDataSetChanged();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView postText, timestamp, usersName, pdfLinkTextView,like_count,dislike_count,comment_count;
        ImageView postImage, usersProfileImage,like_button,dislike_button,comment_button;
        LinearLayout postToProfile;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            usersName = itemView.findViewById(R.id.usersName);
            usersProfileImage = itemView.findViewById(R.id.usersProfileImage);
            postText = itemView.findViewById(R.id.PostText);
            timestamp = itemView.findViewById(R.id.textViewTime);
            postImage = itemView.findViewById(R.id.PostImage);
            postToProfile = itemView.findViewById(R.id.postToProfile);
            pdfLinkTextView = itemView.findViewById(R.id.pdfLinkTextView);
            like_button=itemView.findViewById(R.id.like_button);
            like_count=itemView.findViewById(R.id.like_count);
            dislike_button=itemView.findViewById(R.id.dislike_button);
            dislike_count=itemView.findViewById(R.id.dislike_count);
            comment_button=itemView.findViewById(R.id.comment_button);
            comment_count=itemView.findViewById(R.id.comment_count);
        }
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
