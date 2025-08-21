package com.example.estudy;

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PostPage extends AppCompatActivity {

    private static final int GALLERY_REQUEST_CODE = 100,PICK_PDF_REQUEST = 2;

    private EditText postInput;
    private ImageButton addImageButton, addPdfButton;
    private Button postButton;
    private ImageView imagePreview;
    private RecyclerView postsRecyclerView,commentsRecyclerView;
    private StorageReference storageReference;
    private Uri imageUri = null,pdfUri=null;

    private List<PostModel> postList;
    private PostAdapter postAdapter;
    private String userEmail, userName, userProfileUrl,postId;
    FirebaseAuth auth = FirebaseAuth.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_page);

        // Initialize Firebase storage reference
        storageReference = FirebaseStorage.getInstance().getReference();

        // Initialize views
        postInput = findViewById(R.id.post_input);
        addImageButton = findViewById(R.id.add_image_button);
        addPdfButton = findViewById(R.id.add_pdf_button);
        postButton = findViewById(R.id.post_button);
        imagePreview = findViewById(R.id.image_preview);
        postsRecyclerView = findViewById(R.id.posts_recyclerview);

        Intent intent = getIntent();
        userEmail = intent.getStringExtra("USER_EMAIL");
        // Get the postId from the intent
        postId = getIntent().getStringExtra("postId");

        // Initialize post list and adapter
        postList = new ArrayList<>();
        postAdapter = new PostAdapter(postList, this);

        postAdapter.setOnPostDeleteListener(this::deletePost);

        postsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        postsRecyclerView.setAdapter(postAdapter);

        // Set up button click listeners
        addPdfButton.setOnClickListener(v -> openPdfPicker());
        addImageButton.setOnClickListener(v -> openGallery());
        postButton.setOnClickListener(v -> {
            String postText = postInput.getText().toString().trim();
            if (!postText.isEmpty() || imageUri != null || pdfUri != null) {
                retrieveUserNameAndPost(postText);
            } else {
                Toast.makeText(PostPage.this, "Enter text or select an image", Toast.LENGTH_SHORT).show();
            }
        });

        loadPostsFromFirebase();
    }

    private void openGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(galleryIntent, GALLERY_REQUEST_CODE);
    }
    private void openPdfPicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/pdf");
        startActivityForResult(Intent.createChooser(intent, "Select PDF"), PICK_PDF_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == GALLERY_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            imagePreview.setImageURI(imageUri);
            imagePreview.setVisibility(View.VISIBLE);
        }else if (requestCode == PICK_PDF_REQUEST && resultCode == RESULT_OK && data != null) {
            pdfUri = data.getData();
            Toast.makeText(this, "PDF selected", Toast.LENGTH_SHORT).show();
        }
    }
    private String getRelativeTime(long timestamp) {
        return android.text.format.DateUtils.getRelativeTimeSpanString(
                timestamp,
                System.currentTimeMillis(),
                android.text.format.DateUtils.MINUTE_IN_MILLIS
        ).toString();
    }



    private void retrieveUserNameAndPost(String postText) {
        if (userEmail != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(encodeEmail(userEmail))
                    .child("RegistrationPageInformation");

            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        userName = dataSnapshot.child("name").getValue(String.class);
                        userProfileUrl = dataSnapshot.child("profilePictureUrl").getValue(String.class);

                        if (userName != null) {
                            uploadPost(postText);
                        } else {
                            Toast.makeText(PostPage.this, "Failed to retrieve user name", Toast.LENGTH_SHORT).show();
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(PostPage.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void uploadPost(String postText) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Uploading...");
        progressDialog.show();

        // Initialize likes and dislikes maps as empty
        Map<String, Boolean> likes = new HashMap<>();
        Map<String, Boolean> dislikes = new HashMap<>();

        // Handle image and PDF uploads
        if (imageUri != null) {
            uploadImage(postText, progressDialog,likes,dislikes);
        } else if (pdfUri != null) {
            uploadPdf(postText, progressDialog,likes,dislikes);
        } else {
            progressDialog.dismiss();
            savePostToDatabase(postText, null, null,null,null,likes,dislikes);
        }
    }


    private void uploadImage(String postText, ProgressDialog progressDialog,Map<String, Boolean> likes, Map<String, Boolean> dislikes) {
        String fileName = UUID.randomUUID().toString();
        StorageReference ref = storageReference.child("images/" + fileName);

        ref.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                    progressDialog.dismiss();
                    String imageUrl = uri.toString();
                    String imagePath = "images/" + fileName; // Path to save in database

                    savePostToDatabase(postText, imageUrl, imagePath, null, null,likes, dislikes);
                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(PostPage.this, "Image upload failed", Toast.LENGTH_SHORT).show();
                });
    }

    private void uploadPdf(String postText, ProgressDialog progressDialog,Map<String, Boolean> likes, Map<String, Boolean> dislikes) {
        String fileName = UUID.randomUUID().toString();
        StorageReference ref = storageReference.child("pdfs/" + fileName);

        ref.putFile(pdfUri)
                .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                    progressDialog.dismiss();
                    String pdfUrl = uri.toString();
                    String pdfPath = "pdfs/" + fileName; // Path to save in database

                    savePostToDatabase(postText, null, null, pdfUrl, pdfPath,likes,dislikes);
                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(PostPage.this, "PDF upload failed", Toast.LENGTH_SHORT).show();
                });
    }

    private void savePostToDatabase(String postText, String imageUrl, String imagePath, String pdfUrl, String pdfPath, Map<String, Boolean> likes, Map<String, Boolean> dislikes) {
        long timestamp = System.currentTimeMillis();
        DatabaseReference postsRef = FirebaseDatabase.getInstance().getReference("posts").child("Email");
        DatabaseReference postsRef2 = FirebaseDatabase.getInstance().getReference("posts").child("Time");
        String postId = postsRef.push().getKey();

        PostModel post = new PostModel(postId, userProfileUrl, userEmail, userName, postText, imageUrl, pdfUrl, timestamp, userEmail, imagePath, pdfPath,likes,dislikes,0);

        if (postId != null) {
            postsRef.child(encodeEmail(userEmail)).child(postId).setValue(post)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(PostPage.this, "Post uploaded successfully", Toast.LENGTH_SHORT).show();
                            postInput.setText("");
                            imagePreview.setVisibility(View.GONE);
                            imageUri = null;
                            pdfUri = null;
                        } else {
                            Toast.makeText(PostPage.this, "Failed to upload post", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
        if (postId != null) {
            postsRef2.child(postId).setValue(post)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(PostPage.this, "Post uploaded successfully", Toast.LENGTH_SHORT).show();
                            postInput.setText("");
                            imagePreview.setVisibility(View.GONE);
                            imageUri = null;
                            pdfUri = null;
                        } else {
                            Toast.makeText(PostPage.this, "Failed to upload post", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }


    private void loadPostsFromFirebase() {
        //loadCommentCount(postId);
        DatabaseReference postRef = FirebaseDatabase.getInstance().getReference("posts").child("Email").child(encodeEmail(userEmail));
        postRef.orderByChild("timestamp").addValueEventListener(new ValueEventListener() {
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                postList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    PostModel post = snapshot.getValue(PostModel.class);
                    if (post != null) {

                        postList.add(0, post);  // Adds each post to the start of the list
                    }
                }
                postAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(PostPage.this, "Failed to load posts", Toast.LENGTH_SHORT).show();
            }
        });

    }

    private void deletePost(String postId, String userEmail) {
        DatabaseReference userPostsRef = FirebaseDatabase.getInstance().getReference("posts")
                .child("Email").child(encodeEmail(userEmail)).child(postId);
        DatabaseReference timePostsRef = FirebaseDatabase.getInstance().getReference("posts")
                .child("Time").child(postId);
        DatabaseReference commentRef=FirebaseDatabase.getInstance().getReference("comments").child(postId);

        userPostsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String imagePath = snapshot.child("imagePath").getValue(String.class);
                    String pdfPath = snapshot.child("pdfPath").getValue(String.class);

                    // Delete the image if the path exists
                    if (imagePath != null) {
                        StorageReference imageRef = FirebaseStorage.getInstance().getReference(imagePath);
                        imageRef.delete().addOnSuccessListener(aVoid ->
                                Log.d("Delete", "Image deleted successfully")
                        ).addOnFailureListener(e ->
                                Log.e("Delete", "Failed to delete image: " + e.getMessage())
                        );
                    }else {
                        Log.d("Delete", "No image to delete.");
                    }

                    // Delete the PDF if the path exists
                    if (pdfPath != null) {
                        StorageReference pdfRef = FirebaseStorage.getInstance().getReference(pdfPath);
                        pdfRef.delete().addOnSuccessListener(aVoid ->
                                Log.d("Delete", "PDF deleted successfully")
                        ).addOnFailureListener(e ->
                                Log.e("Delete", "Failed to delete PDF: " + e.getMessage())
                        );
                    }else {
                        Log.d("Delete", "No PDF to delete.");
                    }

                    // Delete post data from Firebase
                    userPostsRef.removeValue().addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            timePostsRef.removeValue().addOnCompleteListener(timeTask -> {
                                if (timeTask.isSuccessful()) {
                                    Toast.makeText(PostPage.this, "Post deleted successfully", Toast.LENGTH_SHORT).show();
                                    loadPostsFromFirebase(); // Refresh posts after deletion
                                } else {
                                    Toast.makeText(PostPage.this, "Failed to delete post from time path", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            Toast.makeText(PostPage.this, "Failed to delete post from user path", Toast.LENGTH_SHORT).show();
                        }
                    });
                }else {
                    Log.d("Delete", "Post not found in database.");
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(PostPage.this, "Failed to retrieve post data for deletion", Toast.LENGTH_SHORT).show();
            }
        });
    }


    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
