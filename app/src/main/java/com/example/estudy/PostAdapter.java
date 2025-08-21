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
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;

import java.util.List;
import java.util.Map;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private static List<PostModel> postList;
    private final Context context;
    private static OnPostDeleteListener deleteListener;
    private DatabaseReference postsRef;
    private String currentUserEmail, userProfileUrl;


    public interface OnPostDeleteListener {
        void onDelete(String postId, String userEmail);
    }

    public void setOnPostDeleteListener(OnPostDeleteListener listener) {
        this.deleteListener = listener;
    }


    public PostAdapter(List<PostModel> postList, Context context) {
        this.postList = postList;
        this.context = context;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        PostModel post = postList.get(position);

        // Set post text and user name
        holder.postText.setText(post.getText() != null ? post.getText() : "No content");
        holder.usersName.setText(post.getName() != null ? post.getName() : "Unknown User");


        // Set timestamp
        if (post.getTimestamp() > 0) {
            String relativeTime = getRelativeTime(post.getTimestamp());
            holder.timestamp.setText(relativeTime);
        } else {
            holder.timestamp.setText("No date available");
        }

        // Display post image
        if (post.getImageUrl() != null) {
            holder.postImage.setVisibility(View.VISIBLE);
            Glide.with(context).load(post.getImageUrl()).into(holder.postImage);
        } else {
            holder.postImage.setVisibility(View.GONE);
        }

        // Handle PDF link if exists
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


        String postEmail = post.getUserEmail();
        if (postEmail != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(encodeEmail(encodeEmail(postEmail)))
                    .child("RegistrationPageInformation");
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        userProfileUrl = dataSnapshot.child("profilePictureUrl").getValue(String.class);
                        loadUserProfileImage(holder,userProfileUrl, post.getUserEmail());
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
                    Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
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

    @SuppressLint("NotifyDataSetChanged")
    public void updatePostList(List<PostModel> newPostList) {
        this.postList = newPostList;
        notifyDataSetChanged();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView postText, timestamp, usersName, pdfLinkTextView,like_count,dislike_count,comment_count;
        ImageView postImage, usersProfileImage, delete_post_button,like_button,dislike_button,comment_button;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            usersName = itemView.findViewById(R.id.usersName);
            usersProfileImage = itemView.findViewById(R.id.usersProfileImage);
            postText = itemView.findViewById(R.id.PostText);
            timestamp = itemView.findViewById(R.id.textViewTime);
            postImage = itemView.findViewById(R.id.PostImage);
            pdfLinkTextView = itemView.findViewById(R.id.pdfLinkTextView);
            delete_post_button = itemView.findViewById(R.id.delete_post_button);
            like_button=itemView.findViewById(R.id.like_button);
            like_count=itemView.findViewById(R.id.like_count);
            dislike_button=itemView.findViewById(R.id.dislike_button);
            dislike_count=itemView.findViewById(R.id.dislike_count);
            comment_button=itemView.findViewById(R.id.comment_button);
            comment_count=itemView.findViewById(R.id.comment_count);


            delete_post_button.setOnClickListener(v -> {
                if (deleteListener != null) {
                    PostModel post = postList.get(getAdapterPosition());
                    deleteListener.onDelete(post.getPostId(), post.getUserEmail());
                }
            });
        }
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

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
