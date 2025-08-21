package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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

import java.util.ArrayList;

public class MentorList extends AppCompatActivity {

    private ArrayList<MentorItemModel> arrItem = new ArrayList<>();
    private RecyclerMentorItemAdapter adapter;
    private TextView mentorList;
    private String userEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mentor_list);

        mentorList = findViewById(R.id.mentorList);

        RecyclerView mentorListRecyclerView = findViewById(R.id.recylermentorlist);
        mentorListRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialize adapter
        adapter = new RecyclerMentorItemAdapter(this, arrItem);
        mentorListRecyclerView.setAdapter(adapter);

        Intent intent = getIntent();
        userEmail = intent.getStringExtra("USER_EMAIL");

        // Fetch mentor data and count in one go
        fetchMentorDataAndCount(userEmail);
    }

    private void fetchMentorDataAndCount(String userEmail) {
        DatabaseReference mentorRef = FirebaseDatabase.getInstance()
                .getReference("Mentors")
                .child(encodeEmail(userEmail));

        mentorRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int count = 0;  // Initialize mentor count
                arrItem.clear();  // Clear previous data

                for (DataSnapshot mentorSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot nameSnapshot : mentorSnapshot.getChildren()) {
                        String mentorName = nameSnapshot.child("Name").getValue(String.class);
                        String mentorEmail = nameSnapshot.child("Email").getValue(String.class);

                        // Add mentor to the list if both name and email are not null
                        if (mentorName != null && mentorEmail != null) {
                            arrItem.add(new MentorItemModel(mentorName, mentorEmail, userEmail));
                            count++;  // Increment count for each mentor
                        }
                    }
                }

                // Update UI with the mentor count
                mentorList.setText("Mentors: " + count);

                // Notify adapter of changes in the data set
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                // Handle errors gracefully
                Toast.makeText(MentorList.this, "Failed to load mentors: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("FirebaseError", "Error fetching mentor data: " + databaseError.getMessage());
            }
        });
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
