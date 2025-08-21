package com.example.estudy;

import android.content.Intent;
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

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    private FirebaseStorage storage;
    private StorageReference storageReference;
    private DatabaseReference databaseReference;
    private List<user3> userList;
    private String name, email, Name;

    public UserAdapter(List<user3> userList) {
        this.userList = userList;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.user_item, parent, false);
        return new UserViewHolder(view);
    }
    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        user3 user = userList.get(position);
        String name = user.getName();
        String OwnEmail = user.getEmail1();
        String SearchingEmail = user.getEmail2();
        holder.search_name.setText(name);

        // Set up a click listener for the item
        holder.SearchItem.setOnClickListener(v -> {
            DatabaseReference nameRef = FirebaseDatabase.getInstance()
                    .getReference("Mentors")
                    .child(encodeEmail(OwnEmail))
                    .child(name)
                    .child(encodeEmail(SearchingEmail))
                    .child("Name");

            nameRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    String retrievedName = dataSnapshot.getValue(String.class);

                    Intent intent;
                    if (retrievedName != null && retrievedName.equals(name)) {
                        intent = new Intent(v.getContext(), OthersProfile2.class);
                    } else {
                        intent = new Intent(v.getContext(), OthersProfile.class);
                    }

                    // Add extras to the intent
                    intent.putExtra("OwnEmail", OwnEmail);
                    intent.putExtra("SearchingEmail", SearchingEmail);

                    // Start the activity
                    v.getContext().startActivity(intent);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.e("FirebaseError", "Error retrieving name: " + databaseError.getMessage());
                }
            });
        });




        // Load the profile image
        storage = FirebaseStorage.getInstance();
        storageReference = storage.getReference();
        String encodedEmail = encodeEmail(user.getEmail2().trim());
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(encodedEmail).child("RegistrationPageInformation");

        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                String profilePicUrl = dataSnapshot.child("profilePictureUrl").getValue(String.class);
                if (profilePicUrl != null && !profilePicUrl.isEmpty()) {
                    Picasso.get()
                            .load(profilePicUrl)
                            .placeholder(R.drawable.defaultpic)
                            .error(R.drawable.defaultpic)
                            .resize(100, 120)
                            .into(holder.userItemProfile);
                } else {
                    holder.userItemProfile.setImageResource(R.drawable.defaultpic);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
                holder.userItemProfile.setImageResource(R.drawable.defaultpic);
            }
        });
        //return name;
    }


    @Override
    public int getItemCount() {
        return userList.size();
    }

    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView search_name;
        ImageView userItemProfile;
        private LinearLayout SearchItem;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            search_name = itemView.findViewById(R.id.search_name);
            userItemProfile = itemView.findViewById(R.id.userItemProfile); // Assuming user_item layout contains this ID
            SearchItem = itemView.findViewById(R.id.SearchItem);
        }
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
