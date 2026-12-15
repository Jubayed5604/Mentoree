package com.example.estudy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/** Comments on one post. Anyone can comment; you can delete your own comments. */
public class CommentsActivity extends BaseActivity {

    private static final String EXTRA_POST_ID = "postId";
    private static final String EXTRA_POST_TEXT = "postText";
    private static final String EXTRA_POST_AUTHOR = "postAuthor";

    public static Intent intent(Context context, PostModel post) {
        return new Intent(context, CommentsActivity.class)
                .putExtra(EXTRA_POST_ID, post.getPostId())
                .putExtra(EXTRA_POST_TEXT, post.getText())
                .putExtra(EXTRA_POST_AUTHOR, post.getName());
    }

    private String postId;
    private final List<Comment> comments = new ArrayList<>();
    private CommentAdapter adapter;
    private RecyclerView list;
    private View emptyState;
    private TextInputEditText input;
    private Query query;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_comments);
        setupToolbar(R.id.toolbar, getString(R.string.comments_title));

        TextView author = findViewById(R.id.postAuthor);
        TextView text = findViewById(R.id.postText);
        String authorName = getIntent().getStringExtra(EXTRA_POST_AUTHOR);
        String postText = getIntent().getStringExtra(EXTRA_POST_TEXT);
        author.setText(authorName == null ? getString(R.string.unknown_user) : authorName);
        text.setText(Ui.isEmpty(postText) ? getString(R.string.post_has_attachment) : postText);

        list = findViewById(R.id.commentsList);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        list.setLayoutManager(lm);
        adapter = new CommentAdapter();
        list.setAdapter(adapter);
        emptyState = findViewById(R.id.emptyState);
        input = findViewById(R.id.composerInput);
        Images.avatarFor(findViewById(R.id.myAvatar), me);
        findViewById(R.id.sendButton).setOnClickListener(v -> send());

        query = Db.comments(postId).orderByChild("timestamp");
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                comments.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Comment c = child.getValue(Comment.class);
                    if (c == null || Ui.isEmpty(c.getText())) continue;
                    if (c.getCommentId() == null) c.setCommentId(child.getKey());
                    comments.add(c);
                }
                adapter.notifyDataSetChanged();
                emptyState.setVisibility(comments.isEmpty() ? View.VISIBLE : View.GONE);
                if (!comments.isEmpty()) list.scrollToPosition(comments.size() - 1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(CommentsActivity.this, getString(R.string.error_generic));
            }
        };
        query.addValueEventListener(listener);
    }

    private void send() {
        String text = Ui.text(input);
        if (text.isEmpty()) return;
        String id = Db.comments(postId).push().getKey();
        if (id == null) return;
        input.setText("");
        UserCache.get(me, profile -> {
            String name = profile.name != null ? profile.name : Session.name(this);
            Comment comment = new Comment(id, me, name, text, System.currentTimeMillis());
            Db.comments(postId).child(id).setValue(comment)
                    .addOnFailureListener(e -> {
                        input.setText(text);
                        Ui.toast(this, R.string.error_generic);
                    });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (query != null && listener != null) query.removeEventListener(listener);
    }

    private class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Comment c = comments.get(position);
            h.name.setText(Ui.isEmpty(c.getName()) ? getString(R.string.unknown_user) : c.getName());
            h.text.setText(c.getText());
            h.time.setText(TimeFormat.relative(c.getTimestamp()));
            Images.avatarFor(h.avatar, c.getUserEmail());
            View.OnClickListener open = v -> {
                if (c.getUserEmail() != null) startActivity(ProfileActivity.intent(CommentsActivity.this, c.getUserEmail()));
            };
            h.avatar.setOnClickListener(open);
            h.name.setOnClickListener(open);
            boolean mine = c.getUserEmail() != null && Db.key(c.getUserEmail()).equals(Db.key(me));
            if (mine) {
                h.itemView.setOnLongClickListener(v -> {
                    new MaterialAlertDialogBuilder(CommentsActivity.this)
                            .setMessage(R.string.delete_comment_message)
                            .setNegativeButton(R.string.cancel, null)
                            .setPositiveButton(R.string.delete, (d, w) ->
                                    Db.comments(postId).child(c.getCommentId()).removeValue())
                            .show();
                    return true;
                });
            } else {
                h.itemView.setOnLongClickListener(null);
            }
        }

        @Override
        public int getItemCount() {
            return comments.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final ImageView avatar;
            final TextView name, text, time;

            Holder(View v) {
                super(v);
                avatar = v.findViewById(R.id.commentAvatar);
                name = v.findViewById(R.id.commentAuthor);
                text = v.findViewById(R.id.commentText);
                time = v.findViewById(R.id.commentTime);
            }
        }
    }
}
