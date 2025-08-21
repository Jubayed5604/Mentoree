package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;

public class ChatBox extends AppCompatActivity {

    private RecyclerView ownMessagesRecyclerView;
    private EditText messageInput;
    private ImageButton sendButton;
    private MessageAdapter messageAdapter;
    private final ArrayList<Message> messagesList = new ArrayList<>();
    private final HashSet<String> messageIds = new HashSet<>();

    private DatabaseReference chatRefOwn, chatRefOther, userRef;
    private String ownEmail, searchingEmail, mentorName;
    private TextView mentorNameTextView;
    private ImageView mentorPhoto;
    private LinearLayout mentorProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_box);

        // Retrieve emails from Intent
        Intent intent = getIntent();
        ownEmail = intent.getStringExtra("OwnEmail");
        searchingEmail = intent.getStringExtra("SearchingEmail");

        if (ownEmail == null || searchingEmail == null) {
            Toast.makeText(this, "Invalid user information!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        messageInput = findViewById(R.id.messageInput);
        sendButton = findViewById(R.id.sendButton);
        mentorNameTextView = findViewById(R.id.MentorName);
        mentorPhoto = findViewById(R.id.MentorPhoto);
        mentorProfile = findViewById(R.id.MentorProfile);
        ownMessagesRecyclerView = findViewById(R.id.ownMessagesRecyclerView);

        // Set up RecyclerView
        ownMessagesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        messageAdapter = new MessageAdapter(messagesList, ownEmail, searchingEmail);
        ownMessagesRecyclerView.setAdapter(messageAdapter);

        // Firebase references
        chatRefOwn = FirebaseDatabase.getInstance().getReference("Chats")
                .child(encodeEmail(ownEmail)).child(encodeEmail(searchingEmail));
        chatRefOther = FirebaseDatabase.getInstance().getReference("Chats")
                .child(encodeEmail(searchingEmail)).child(encodeEmail(ownEmail));
        userRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(encodeEmail(searchingEmail)).child("RegistrationPageInformation");

        // Load mentor data
        loadMentorInfo();

        // Set mentor profile click listener
        mentorProfile.setOnClickListener(v -> openMentorProfile());

        // Load messages
        loadMessages();

        // Set send button click listener
        sendButton.setOnClickListener(v -> sendMessage());
    }

    private void loadMentorInfo() {
        userRef.get().addOnSuccessListener(snapshot -> {
            String name = snapshot.child("name").getValue(String.class);
            String profilePic = snapshot.child("profilePictureUrl").getValue(String.class);

            if (name != null) {
                mentorName = name;
                mentorNameTextView.setText(name);
            }
            Glide.with(this)
                    .load(profilePic)
                    .placeholder(R.drawable.defaultpic)
                    .error(R.drawable.defaultpic)
                    .into(mentorPhoto);
        }).addOnFailureListener(error ->
                Toast.makeText(this, "Failed to load mentor info: " + error.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    private void loadMessages() {
        ChildEventListener messageListener = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                String messageContent = snapshot.child("messageContent").getValue(String.class);
                String senderEmail = snapshot.child("senderEmail").getValue(String.class);
                String timestamp = snapshot.child("timestamp").getValue(String.class);
                String messageId = snapshot.getKey();

                if (messageContent != null && senderEmail != null && timestamp != null && messageId != null) {
                    if (messageIds.add(messageId)) { // Add only if it's not a duplicate
                        messagesList.add(new Message(senderEmail, messageContent, timestamp, messageId));
                        messageAdapter.notifyItemInserted(messagesList.size() - 1);
                        ownMessagesRecyclerView.scrollToPosition(messagesList.size() - 1);
                    }
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) { }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) { }

            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) { }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChatBox.this, "Failed to load messages: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        chatRefOwn.addChildEventListener(messageListener);
    }

    private void sendMessage() {
        String messageText = messageInput.getText().toString().trim();
        if (messageText.isEmpty()) {
            Toast.makeText(this, "Message cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        String messageId = chatRefOwn.push().getKey();
        if (messageId != null) {
            String timestamp = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
            Message message = new Message(ownEmail, messageText, timestamp, messageId);

            // Push message to both references
            chatRefOwn.child(messageId).setValue(message);
            chatRefOther.child(messageId).setValue(message);

            // Clear input field
            messageInput.setText("");
        } else {
            Toast.makeText(this, "Failed to send message.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openMentorProfile() {
        DatabaseReference nameRef = FirebaseDatabase.getInstance()
                .getReference("Mentors")
                .child(encodeEmail(ownEmail))
                .child(mentorName)
                .child(encodeEmail(searchingEmail))
                .child("Name");

        nameRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String retrievedName = snapshot.getValue(String.class);
                Intent intent;
                if (retrievedName != null && retrievedName.equals(mentorName)) {
                    intent = new Intent(ChatBox.this, OthersProfile2.class);
                } else {
                    intent = new Intent(ChatBox.this, OthersProfile.class);
                }
                intent.putExtra("OwnEmail", ownEmail);
                intent.putExtra("SearchingEmail", searchingEmail);
                startActivity(intent);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving mentor profile: " + databaseError.getMessage());
            }
        });
    }

    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
