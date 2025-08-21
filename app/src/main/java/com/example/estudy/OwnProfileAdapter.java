package com.example.estudy;

import android.annotation.SuppressLint;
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
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.squareup.picasso.Picasso;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OwnProfileAdapter extends RecyclerView.Adapter<OwnProfileAdapter.PostViewHolder> {
    private List<PostModel> postList;
    private final Context context;
    private String OwnName, OwnEmail, userProfileUrl;

    public OwnProfileAdapter(List<PostModel> postList, Context context) {
        this.postList = postList;
        this.context = context;

    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        PostModel post = postList.get(position);
        holder.postText.setText(post.getText() != null ? post.getText() : "No content");
        holder.usersName.setText(post.getName() != null ? post.getName() : "Unknown User");

        String OthersEmail = post.getUserEmail();
        // Check for null values before comparing OwnEmail and OthersEmail
        if (OwnEmail != null && OthersEmail != null) {
            holder.postToProfile.setOnClickListener(v -> {
                if (OthersEmail.equals(OwnEmail)) {
                    Intent intent = new Intent(v.getContext(), OwnProfile.class);
                    intent.putExtra("USER_EMAIL", OwnEmail);
                    v.getContext().startActivity(intent);
                } else {
                    Intent intent = new Intent(v.getContext(), OthersProfile.class);
                    intent.putExtra("OwnEmail", OwnEmail);
                    intent.putExtra("SearchingEmail", OthersEmail);
                    v.getContext().startActivity(intent);
                }
            });
        } else {
            Log.d("EmailCheck", "OwnEmail or OthersEmail is null.");
        }

        if (post.getTimestamp() > 0) {
            String relativeTime = getRelativeTime(post.getTimestamp());
            holder.timestamp.setText(relativeTime);
        } else {
            holder.timestamp.setText("No date available");
        }

        if (post.getImageUrl() != null) {
            holder.postImage.setVisibility(View.VISIBLE);
            Glide.with(context).load(post.getImageUrl()).into(holder.postImage);
        } else {
            holder.postImage.setVisibility(View.GONE);
        }
        // Handle PDF link if it exists
        if (post.getPdfUrl() != null) {
            holder.pdfLinkTextView.setVisibility(View.VISIBLE);
            holder.pdfLinkTextView.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(post.getPdfUrl()));
                context.startActivity(intent);
            });
        } else {
            holder.pdfLinkTextView.setVisibility(View.GONE);
        }
        profilePicRetrieve(post,post.getUserEmail());
        loadUserProfileImage(holder, userProfileUrl, post.getUserEmail());
    }
    private void profilePicRetrieve( PostModel post,String userEmail){
        String postEmail = post.getUserEmail();
        if (postEmail != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(encodeEmail(encodeEmail(userEmail)))
                    .child("RegistrationPageInformation");
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        userProfileUrl = dataSnapshot.child("profilePictureUrl").getValue(String.class);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {

                }
            });
        }
    }

    private void loadUserProfileImage(PostViewHolder holder, String profileUrl, String userEmail) {
        if (profileUrl != null && !profileUrl.isEmpty()) {
            Picasso.get().load(profileUrl)
                    .placeholder(R.drawable.defaultpic)
                    .error(R.drawable.defaultpic)
                    .resize(100, 120)
                    .into(holder.usersProfileImage);
        } else if (userEmail != null && !userEmail.isEmpty()) {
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

        if (seconds < 60) {
            return "just now";
        } else if (minutes < 60) {
            return minutes + " minutes ago";
        } else if (hours < 24) {
            return hours + " hours ago";
        } else if (days < 30) {
            return days + " days ago";
        } else if (months < 12) {
            return months + " months ago";
        } else {
            return years + " years ago";
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updatePostList(List<PostModel> newPostList) {
        this.postList = newPostList;
        notifyDataSetChanged();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView postText, timestamp, usersName, pdfLinkTextView;
        ImageView postImage, usersProfileImage;
        private LinearLayout postToProfile;


        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            usersName = itemView.findViewById(R.id.usersName);
            usersProfileImage = itemView.findViewById(R.id.usersProfileImage);
            postText = itemView.findViewById(R.id.PostText);
            timestamp = itemView.findViewById(R.id.textViewTime);
            postImage = itemView.findViewById(R.id.PostImage);
            postToProfile = itemView.findViewById(R.id.postToProfile);
            pdfLinkTextView = itemView.findViewById(R.id.pdfLinkTextView);
        }
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
