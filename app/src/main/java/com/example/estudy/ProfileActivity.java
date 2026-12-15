package com.example.estudy;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.FirebaseStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One profile screen for everybody. It replaces OwnProfile, OthersProfile and OthersProfile2
 * (three copies of the same screen). On your own profile you can change your photos, edit your
 * details and sign out; on someone else's you can add or remove them as a mentor and message them.
 */
public class ProfileActivity extends TabActivity {

    private static final String EXTRA_EMAIL = "profileEmail";

    public static Intent intent(Context context, String email) {
        return new Intent(context, ProfileActivity.class).putExtra(EXTRA_EMAIL, Db.email(email));
    }

    private String profileEmail;
    private boolean own;
    private String profileName;
    private boolean isMentor;

    private ImageView avatar, cover;
    private TextView nameView, emailView, postsCount, mentorsCount;
    private MaterialButton primaryButton, messageButton;
    private LinearLayout aboutRows;
    private View aboutCard, skillsCard, emptyPosts;
    private TextView aboutMe;
    private ChipGroup skillsGroup;
    private LinearProgressIndicator uploadProgress;
    private PostAdapter postAdapter;

    private final List<Runnable> cleanup = new ArrayList<>();
    private boolean pickingCover;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) uploadPhoto(uri, pickingCover);
            });

    @Override
    protected int tabId() {
        return R.id.nav_profile;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_profile);
        bindViews();
        load(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String email = intent.getStringExtra(EXTRA_EMAIL);
        if (email != null && !Db.key(email).equals(Db.key(profileEmail))) {
            setIntent(intent);
            stopListening();
            load(intent);
        }
    }

    private void bindViews() {
        avatar = findViewById(R.id.profileAvatar);
        cover = findViewById(R.id.profileCover);
        nameView = findViewById(R.id.profileName);
        emailView = findViewById(R.id.profileEmail);
        postsCount = findViewById(R.id.postsCount);
        mentorsCount = findViewById(R.id.mentorsCount);
        primaryButton = findViewById(R.id.primaryButton);
        messageButton = findViewById(R.id.messageButton);
        aboutRows = findViewById(R.id.aboutRows);
        aboutCard = findViewById(R.id.aboutCard);
        aboutMe = findViewById(R.id.aboutMe);
        skillsCard = findViewById(R.id.skillsCard);
        skillsGroup = findViewById(R.id.skillsGroup);
        emptyPosts = findViewById(R.id.emptyPosts);
        uploadProgress = findViewById(R.id.uploadProgress);

        RecyclerView posts = findViewById(R.id.profilePosts);
        posts.setLayoutManager(new LinearLayoutManager(this));
        posts.setNestedScrollingEnabled(false);
        postAdapter = new PostAdapter(this, me);
        posts.setAdapter(postAdapter);
    }

    private void load(Intent intent) {
        String email = intent.getStringExtra(EXTRA_EMAIL);
        profileEmail = email == null ? me : Db.email(email);
        own = Db.key(profileEmail).equals(Db.key(me));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.getMenu().clear();
        View bottomNav = findViewById(R.id.bottomNav);
        if (own) {
            toolbar.setNavigationIcon(null);
            toolbar.setTitle(R.string.nav_profile);
            toolbar.inflateMenu(R.menu.menu_profile);
            toolbar.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_edit_profile) {
                    startActivity(new Intent(this, EditProfileActivity.class));
                    return true;
                } else if (item.getItemId() == R.id.action_logout) {
                    confirmLogout();
                    return true;
                }
                return false;
            });
            bottomNav.setVisibility(View.VISIBLE);
            setupBottomNav();
        } else {
            setupToolbar(R.id.toolbar, getString(R.string.profile_title));
            bottomNav.setVisibility(View.GONE);
        }

        findViewById(R.id.avatarEditBadge).setVisibility(own ? View.VISIBLE : View.GONE);
        findViewById(R.id.coverEditButton).setVisibility(own ? View.VISIBLE : View.GONE);
        if (own) {
            avatar.setOnClickListener(v -> pick(false));
            findViewById(R.id.avatarEditBadge).setOnClickListener(v -> pick(false));
            findViewById(R.id.coverEditButton).setOnClickListener(v -> pick(true));
            primaryButton.setText(R.string.edit_profile);
            primaryButton.setIconResource(R.drawable.ic_edit);
            primaryButton.setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));
            messageButton.setText(R.string.inbox_title);
            messageButton.setIconResource(R.drawable.ic_forum);
            messageButton.setOnClickListener(v -> startActivity(new Intent(this, InboxActivity.class)));
        } else {
            avatar.setOnClickListener(null);
            primaryButton.setOnClickListener(v -> toggleMentor());
            messageButton.setText(R.string.message);
            messageButton.setIconResource(R.drawable.ic_chat);
            messageButton.setOnClickListener(v -> startActivity(ChatActivity.intent(this, profileEmail)));
            listenMentorState();
        }

        emailView.setText(profileEmail);
        listenProfile();
        listenPosts();
        listenMentorCount();
    }

    // ---- Loading -----------------------------------------------------------------------------

    private void listen(DatabaseReference ref, ValueEventListener listener) {
        ref.addValueEventListener(listener);
        cleanup.add(() -> ref.removeEventListener(listener));
    }

    private void stopListening() {
        for (Runnable r : cleanup) r.run();
        cleanup.clear();
    }

    private void listenProfile() {
        listen(Db.user(profileEmail), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                DataSnapshot account = snap.child("RegistrationPageInformation");
                DataSnapshot info = snap.child("Information");
                profileName = account.child("name").getValue(String.class);
                nameView.setText(Ui.isEmpty(profileName) ? getString(R.string.unknown_user) : profileName);
                if (own && profileName != null) Session.setName(ProfileActivity.this, profileName);
                Images.avatar(avatar, account.child("profilePictureUrl").getValue(String.class));
                Images.cover(cover, account.child("coverPhotoUrl").getValue(String.class));

                String about = str(info, "about_me");
                aboutMe.setVisibility(Ui.isEmpty(about) ? View.GONE : View.VISIBLE);
                aboutMe.setText(about);

                aboutRows.removeAllViews();
                String contact = str(info, "contact");
                if (Ui.isEmpty(contact)) contact = account.child("phone").getValue(String.class);
                addRow(R.drawable.ic_school, R.string.field_education, str(info, "edu"));
                addRow(R.drawable.ic_work, R.string.field_workplace, str(info, "workPlace"));
                addRow(R.drawable.ic_location, R.string.field_current_city, str(info, "current_city"));
                addRow(R.drawable.ic_home, R.string.field_hometown, str(info, "homeTown"));
                addRow(R.drawable.ic_phone, R.string.field_contact, contact);
                addRow(R.drawable.ic_link, R.string.field_social_links, str(info, "social_links"));
                boolean hasAbout = aboutRows.getChildCount() > 0 || !Ui.isEmpty(about);
                aboutCard.setVisibility(hasAbout || own ? View.VISIBLE : View.GONE);
                findViewById(R.id.aboutEmpty).setVisibility(!hasAbout && own ? View.VISIBLE : View.GONE);

                skillsGroup.removeAllViews();
                for (DataSnapshot skill : snap.child("Skills").getChildren()) {
                    Object value = skill.getValue();
                    String label = skill.getKey();
                    if (label == null) continue;
                    Chip chip = new Chip(ProfileActivity.this);
                    chip.setText(label);
                    chip.setClickable(false);
                    chip.setChipBackgroundColorResource(R.color.brand_primary_container);
                    chip.setTextColor(getColor(R.color.brand_on_primary_container));
                    chip.setChipStrokeWidth(0f);
                    if (value instanceof String) chip.setContentDescription((String) value);
                    skillsGroup.addView(chip);
                }
                skillsCard.setVisibility(skillsGroup.getChildCount() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(ProfileActivity.this, getString(R.string.error_generic));
            }
        });
    }

    private void listenPosts() {
        listen(Db.postsBy(profileEmail), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<PostModel> posts = PostLists.newestFirst(snapshot);
                postAdapter.submit(posts);
                postsCount.setText(String.valueOf(posts.size()));
                emptyPosts.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void listenMentorCount() {
        listen(Db.mentorsOf(profileEmail), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mentorsCount.setText(String.valueOf(Mentors.fromSnapshot(snapshot).size()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void listenMentorState() {
        listen(Db.mentorsOf(me), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                isMentor = Mentors.contains(snapshot, profileEmail);
                primaryButton.setText(isMentor ? R.string.remove_mentor : R.string.add_mentor);
                primaryButton.setIconResource(isMentor ? R.drawable.ic_check : R.drawable.ic_person_add);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void addRow(int icon, int label, @Nullable String value) {
        if (Ui.isEmpty(value)) return;
        View row = LayoutInflater.from(this).inflate(R.layout.item_info_row, aboutRows, false);
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowLabel)).setText(label);
        ((TextView) row.findViewById(R.id.rowValue)).setText(value);
        aboutRows.addView(row);
    }

    @Nullable
    private static String str(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        return v == null ? null : String.valueOf(v).trim();
    }

    // ---- Actions -----------------------------------------------------------------------------

    private void toggleMentor() {
        primaryButton.setEnabled(false);
        com.google.android.gms.tasks.Task<Void> task = isMentor
                ? Mentors.remove(me, profileEmail)
                : Mentors.add(me, profileName, profileEmail);
        boolean adding = !isMentor;
        task.addOnCompleteListener(t -> {
            primaryButton.setEnabled(true);
            if (t.isSuccessful()) {
                Ui.toast(this, adding ? getString(R.string.mentor_added, profileName)
                        : getString(R.string.mentor_removed, profileName));
            } else {
                Ui.toast(this, R.string.error_generic);
            }
        });
    }

    private void pick(boolean coverPhoto) {
        pickingCover = coverPhoto;
        pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void uploadPhoto(Uri uri, boolean coverPhoto) {
        uploadProgress.setVisibility(View.VISIBLE);
        StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("Users").child(Db.key(me)).child(UUID.randomUUID().toString());
        ref.putFile(uri)
                .continueWithTask(t -> {
                    if (!t.isSuccessful() && t.getException() != null) throw t.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(url -> Db.account(me)
                        .child(coverPhoto ? "coverPhotoUrl" : "profilePictureUrl")
                        .setValue(url.toString())
                        .addOnCompleteListener(t -> {
                            uploadProgress.setVisibility(View.GONE);
                            UserCache.invalidate(me);
                            Ui.toast(this, coverPhoto ? R.string.cover_updated : R.string.photo_updated);
                        }))
                .addOnFailureListener(e -> {
                    uploadProgress.setVisibility(View.GONE);
                    Ui.snack(this, getString(R.string.error_upload));
                });
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.log_out)
                .setMessage(R.string.logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.log_out, (d, w) -> {
                    Session.end(this);
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopListening();
    }
}
