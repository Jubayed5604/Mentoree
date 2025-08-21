package com.example.estudy;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;
import java.util.List;

public class RecyclerMentorItemAdapter extends RecyclerView.Adapter<RecyclerMentorItemAdapter.MentorViewHolder> {
    private Context context;
    private List<MentorItemModel> mentorList;

    public RecyclerMentorItemAdapter(Context context, List<MentorItemModel> mentorList) {
        this.context = context;
        this.mentorList = mentorList;
    }

    @NonNull
    @Override
    public MentorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.mentor_item_row, parent, false);
        return new MentorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MentorViewHolder holder, int position) {
        MentorItemModel mentor = mentorList.get(position);
        String mentorName = mentor.getName();
        String mentorEmail = mentor.getMentorEmailEmail();
        String userEmail = mentor.getUserEmail();

        holder.MentorItemMentor_name.setText(mentorName);

        // Load profile image with Picasso
        String encodedEmail = encodeEmail(mentorEmail);
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference("Users")
                .child(encodedEmail)
                .child("RegistrationPageInformation");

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
                            .into(holder.MentorItemImage);
                } else {
                    holder.MentorItemImage.setImageResource(R.drawable.defaultpic);
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving image URL", databaseError.toException());
                holder.MentorItemImage.setImageResource(R.drawable.defaultpic);
            }
        });

        // Set up click listener
        holder.MentorItemLayout.setOnClickListener(v -> {
            Intent intent = new Intent(context, OthersProfile2.class);
            intent.putExtra("SearchingEmail", mentorEmail);
            intent.putExtra("OwnEmail", userEmail);
            context.startActivity(intent);
        });
        //return mentorName;
    }

    @Override
    public int getItemCount() {
        return mentorList.size();
    }

    public static class MentorViewHolder extends RecyclerView.ViewHolder {
        TextView MentorItemMentor_name;
        ImageView MentorItemImage;
        LinearLayout MentorItemLayout;

        public MentorViewHolder(@NonNull View itemView) {
            super(itemView);
            MentorItemMentor_name = itemView.findViewById(R.id.MentorItemMentor_name);
            MentorItemImage = itemView.findViewById(R.id.MentorItemImage);
            MentorItemLayout = itemView.findViewById(R.id.MentorItemLayout);
        }
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
