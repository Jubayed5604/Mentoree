package com.example.estudy;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Write a new post (text, photo and/or PDF) and manage your own posts. */
public class MyPostsActivity extends TabActivity {

    private static final int MAX_POST_LENGTH = 2000;

    private TextInputEditText input;
    private MaterialButton postButton;
    private ImageView imagePreview;
    private View imagePreviewGroup, pdfChip;
    private TextView pdfChipName, myPostsHeader;
    private LinearProgressIndicator uploadProgress;
    private View emptyState;
    private PostAdapter adapter;

    private Uri imageUri, pdfUri;
    private String pdfName;
    private ValueEventListener myPostsListener;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) return;
                imageUri = uri;
                imagePreviewGroup.setVisibility(View.VISIBLE);
                com.bumptech.glide.Glide.with(this).load(uri).centerCrop().into(imagePreview);
            });

    private final ActivityResultLauncher<String[]> pickPdf =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                pdfUri = uri;
                pdfName = displayName(uri);
                pdfChipName.setText(pdfName == null ? getString(R.string.attached_pdf) : pdfName);
                pdfChip.setVisibility(View.VISIBLE);
            });

    @Override
    protected int tabId() {
        return R.id.nav_post;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_my_posts);

        input = findViewById(R.id.postInput);
        postButton = findViewById(R.id.postButton);
        imagePreview = findViewById(R.id.imagePreview);
        imagePreviewGroup = findViewById(R.id.imagePreviewGroup);
        pdfChip = findViewById(R.id.pdfChip);
        pdfChipName = findViewById(R.id.pdfChipName);
        uploadProgress = findViewById(R.id.uploadProgress);
        emptyState = findViewById(R.id.emptyState);
        myPostsHeader = findViewById(R.id.myPostsHeader);

        Images.avatarFor(findViewById(R.id.composerAvatar), me);

        findViewById(R.id.addImageButton).setOnClickListener(v -> pickImage.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        findViewById(R.id.addPdfButton).setOnClickListener(v -> pickPdf.launch(new String[]{"application/pdf"}));
        findViewById(R.id.removeImage).setOnClickListener(v -> {
            imageUri = null;
            imagePreviewGroup.setVisibility(View.GONE);
        });
        findViewById(R.id.removePdf).setOnClickListener(v -> {
            pdfUri = null;
            pdfName = null;
            pdfChip.setVisibility(View.GONE);
        });
        postButton.setOnClickListener(v -> publish());

        RecyclerView list = findViewById(R.id.myPostsList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setNestedScrollingEnabled(false);
        adapter = new PostAdapter(this, me);
        list.setAdapter(adapter);

        setupBottomNav();
        loadMyPosts();
    }

    private void loadMyPosts() {
        myPostsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<PostModel> posts = PostLists.newestFirst(snapshot);
                adapter.submit(posts);
                myPostsHeader.setText(getString(R.string.my_posts_count, posts.size()));
                emptyState.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(MyPostsActivity.this, getString(R.string.error_load_posts));
            }
        };
        Db.postsBy(me).addValueEventListener(myPostsListener);
    }

    private void publish() {
        String text = Ui.text(input);
        if (text.isEmpty() && imageUri == null && pdfUri == null) {
            Ui.toast(this, R.string.error_empty_post);
            return;
        }
        if (text.length() > MAX_POST_LENGTH) {
            Ui.toast(this, getString(R.string.error_post_too_long, MAX_POST_LENGTH));
            return;
        }
        Ui.hideKeyboard(this);
        setBusy(true);

        // Upload the photo and the PDF in parallel (the old version silently dropped the PDF
        // whenever a photo was attached too).
        StorageReference storage = FirebaseStorage.getInstance().getReference();
        final String imagePath = imageUri == null ? null : "images/" + UUID.randomUUID();
        final String pdfPath = pdfUri == null ? null : "pdfs/" + UUID.randomUUID();
        Task<Uri> imageTask = imagePath == null ? Tasks.forResult(null) : upload(storage.child(imagePath), imageUri);
        Task<Uri> pdfTask = pdfPath == null ? Tasks.forResult(null) : upload(storage.child(pdfPath), pdfUri);

        Tasks.whenAllComplete(imageTask, pdfTask).addOnCompleteListener(all -> {
            if (!imageTask.isSuccessful() || !pdfTask.isSuccessful()) {
                setBusy(false);
                Ui.snack(this, getString(R.string.error_upload));
                return;
            }
            Uri imageUrl = imageTask.getResult();
            Uri pdfUrl = pdfTask.getResult();
            UserCache.get(me, profile -> save(text,
                    imageUrl == null ? null : imageUrl.toString(), imagePath,
                    pdfUrl == null ? null : pdfUrl.toString(), pdfPath, profile));
        });
    }

    private Task<Uri> upload(StorageReference ref, Uri uri) {
        return ref.putFile(uri).continueWithTask(task -> {
            if (!task.isSuccessful() && task.getException() != null) throw task.getException();
            return ref.getDownloadUrl();
        });
    }

    private void save(String text, @Nullable String imageUrl, @Nullable String imagePath,
                      @Nullable String pdfUrl, @Nullable String pdfPath, UserCache.Profile profile) {
        String postId = Db.feed().push().getKey();
        if (postId == null) {
            setBusy(false);
            return;
        }
        PostModel post = new PostModel();
        post.setPostId(postId);
        post.setEmail(me);
        post.setUserEmail(me);
        post.setName(profile.name != null ? profile.name : Session.name(this));
        post.setProfileUrl(profile.photoUrl);
        post.setText(text);
        post.setImageUrl(imageUrl);
        post.setImagePath(imagePath);
        post.setPdfUrl(pdfUrl);
        post.setPdfPath(pdfPath);
        post.setPdfName(pdfUrl == null ? null : pdfName);
        post.setTimestamp(System.currentTimeMillis());

        Map<String, Object> updates = new HashMap<>();
        updates.put(Db.feedPath(postId), post);
        updates.put(Db.userPostPath(me, postId), post);
        Db.root().updateChildren(updates).addOnCompleteListener(task -> {
            setBusy(false);
            if (task.isSuccessful()) {
                input.setText("");
                imageUri = null;
                pdfUri = null;
                pdfName = null;
                imagePreviewGroup.setVisibility(View.GONE);
                pdfChip.setVisibility(View.GONE);
                Ui.toast(this, R.string.post_published);
            } else {
                Ui.snack(this, getString(R.string.error_generic));
            }
        });
    }

    private void setBusy(boolean busy) {
        uploadProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        postButton.setEnabled(!busy);
        input.setEnabled(!busy);
    }

    @Nullable
    private String displayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (myPostsListener != null && me != null) Db.postsBy(me).removeEventListener(myPostsListener);
    }
}
