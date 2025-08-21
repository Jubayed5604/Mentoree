package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchPage extends AppCompatActivity {

    private Spinner searchSpinner;
    private EditText searchName;
    private ProgressBar searchProgressBar;
    private RecyclerView searchRecyclerView;
    private UserAdapter userAdapter;
    private List<user3> userList;
    private Set<String> addedEmails; // Set to track added emails

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_page);

        // Initialize views
        searchName = findViewById(R.id.search_name);
        searchProgressBar = findViewById(R.id.search_progressbar);
        searchRecyclerView = findViewById(R.id.search_recyclerview);
        searchSpinner = findViewById(R.id.search_spinner);

        // Create an ArrayAdapter using the string array and a default spinner layout
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.search_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        searchSpinner.setAdapter(adapter);

        // Initialize user list, adapter, and addedEmails set
        userList = new ArrayList<>();
        userAdapter = new UserAdapter(userList);
        searchRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        searchRecyclerView.setAdapter(userAdapter);
        addedEmails = new HashSet<>();

        Intent intent = getIntent();
        String ownEmail = intent.getStringExtra("USER_EMAIL");

        // Add TextWatcher for instant search as user types
        searchName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String name = s.toString().trim();
                if (!TextUtils.isEmpty(name)) {
                    searchForUser(name, ownEmail);
                } else {
                    userList.clear();
                    addedEmails.clear(); // Clear addedEmails for new search
                    userAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void searchForUser(String name, String ownEmail) {
        searchProgressBar.setVisibility(View.VISIBLE);
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("SearchALL");

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                searchProgressBar.setVisibility(View.GONE);
                userList.clear(); // Clear the previous results
                addedEmails.clear(); // Clear previously added emails

                List<user3> startsWithMatches = new ArrayList<>();
                List<user3> containsMatches = new ArrayList<>();
                String selectedCategory = searchSpinner.getSelectedItem().toString();
                String lowerSearchName = name.toLowerCase();

                if (selectedCategory.equals("By Name")) {
                    for (DataSnapshot nameSnapshot : snapshot.getChildren()) {
                        for (DataSnapshot emailSnapshot : nameSnapshot.getChildren()) {
                            String userName = emailSnapshot.child("Name").getValue(String.class);
                            String searchingEmail = emailSnapshot.child("Email").getValue(String.class);

                            if (userName != null && searchingEmail != null && !ownEmail.equals(searchingEmail)) {
                                String lowerUserName = userName.toLowerCase();

                                // Check if the name matches
                                if (lowerUserName.startsWith(lowerSearchName) && !addedEmails.contains(searchingEmail)) {
                                    startsWithMatches.add(new user3(userName, ownEmail, searchingEmail));
                                    addedEmails.add(searchingEmail);
                                } else if (lowerUserName.contains(lowerSearchName) && !addedEmails.contains(searchingEmail)) {
                                    containsMatches.add(new user3(userName, ownEmail, searchingEmail));
                                    addedEmails.add(searchingEmail);
                                }
                            }
                        }
                    }
                } else if (selectedCategory.equals("By Skill")) {
                    // Pass the snapshot to get skills for each user
                    getSkillsForUser(snapshot, lowerSearchName, ownEmail);
                }

                // After processing all users, update the UI for name matches
                if (!startsWithMatches.isEmpty() || !containsMatches.isEmpty()) {
                    userList.addAll(startsWithMatches);
                    userList.addAll(containsMatches);
                    userAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                searchProgressBar.setVisibility(View.GONE);
                Toast.makeText(SearchPage.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }

    private void getSkillsForUser(DataSnapshot snapshot, String lowerSearchName, String ownEmail) {
        for (DataSnapshot userSnapshot : snapshot.child("Skill").getChildren()) {
            for (DataSnapshot skillSnapshot : userSnapshot.getChildren()) {

                String skill = skillSnapshot.child("skillName").getValue(String.class);
                String email = skillSnapshot.child("Email").getValue(String.class);
                String userName = skillSnapshot.child("Name").getValue(String.class);

                if (skill != null && email != null && !email.equals(ownEmail)) {
                    // Check if the skill matches the search name
                    if (skill.toLowerCase().contains(lowerSearchName) && !addedEmails.contains(email)) {
                        userList.add(new user3(userName, ownEmail, email)); // Add user with matched skill
                        addedEmails.add(email); // Track added email
                    }
                }
            }
        }

        // Notify the adapter for changes after processing skills
        userAdapter.notifyDataSetChanged();
    }
}
