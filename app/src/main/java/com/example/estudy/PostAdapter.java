package com.example.estudy;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * The single post card used on the home feed, "My posts" and profiles. It replaces three near
 * copies of the same adapter, and wires up the like, dislike and comment buttons that were
 * previously drawn but did nothing.
 */
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.Holder> {

    private final Activity activity;
    private final String me;
    private final List<PostModel> posts = new ArrayList<>();

    public PostAdapter(Activity activity, String me) {
        this.activity = activity;
        this.me = me;
    }

    public void submit(List<PostModel> newPosts) {
        posts.clear();
        posts.addAll(newPosts);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        PostModel post = posts.get(position);
        String author = post.author();

        h.name.setText(Ui.isEmpty(post.getName()) ? activity.getString(R.string.unknown_user) : post.getName());
        h.time.setText(TimeFormat.relative(post.getTimestamp()));
        Images.avatarFor(h.avatar, author);

        if (Ui.isEmpty(post.getText())) {
            h.text.setVisibility(View.GONE);
        } else {
            h.text.setVisibility(View.VISIBLE);
            h.text.setText(post.getText());
        }

        if (Images.cleanUrl(post.getImageUrl()) != null) {
            h.image.setVisibility(View.VISIBLE);
            Images.photo(h.image, post.getImageUrl());
            h.image.setOnClickListener(v -> PostActions.openLink(activity, post.getImageUrl()));
        } else {
            h.image.setVisibility(View.GONE);
        }

        if (Images.cleanUrl(post.getPdfUrl()) != null) {
            h.pdf.setVisibility(View.VISIBLE);
            h.pdfName.setText(Ui.isEmpty(post.getPdfName()) ? activity.getString(R.string.attached_pdf) : post.getPdfName());
            h.pdf.setOnClickListener(v -> PostActions.openLink(activity, post.getPdfUrl()));
        } else {
            h.pdf.setVisibility(View.GONE);
        }

        View.OnClickListener openAuthor = v -> {
            if (author != null) activity.startActivity(ProfileActivity.intent(activity, author));
        };
        h.avatar.setOnClickListener(openAuthor);
        h.name.setOnClickListener(openAuthor);

        boolean mine = author != null && Db.key(author).equals(Db.key(me));
        h.delete.setVisibility(mine ? View.VISIBLE : View.GONE);
        h.delete.setOnClickListener(v -> new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.delete_post_title)
                .setMessage(R.string.delete_post_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> PostActions.delete(post)
                        .addOnSuccessListener(x -> Ui.toast(activity, R.string.post_deleted))
                        .addOnFailureListener(e -> Ui.toast(activity, R.string.error_generic)))
                .show());

        bindReactions(h, post);
        h.like.setOnClickListener(v -> {
            PostActions.toggleLike(post, me).addOnFailureListener(e -> Ui.toast(activity, R.string.error_generic));
            bindReactions(h, post);
        });
        h.dislike.setOnClickListener(v -> {
            PostActions.toggleDislike(post, me).addOnFailureListener(e -> Ui.toast(activity, R.string.error_generic));
            bindReactions(h, post);
        });

        h.comment.setText("0");
        h.comment.setTag(R.id.tag_post_id, post.getPostId());
        if (post.getPostId() != null) {
            Db.comments(post.getPostId()).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (post.getPostId().equals(h.comment.getTag(R.id.tag_post_id))) {
                        h.comment.setText(String.valueOf(snapshot.getChildrenCount()));
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
        }
        h.comment.setOnClickListener(v -> activity.startActivity(CommentsActivity.intent(activity, post)));
    }

    private void bindReactions(Holder h, PostModel post) {
        boolean liked = post.likedBy(me);
        boolean disliked = post.dislikedBy(me);
        int neutral = ContextCompat.getColor(activity, R.color.text_secondary);
        int likeColor = liked ? ContextCompat.getColor(activity, R.color.like_active) : neutral;
        int dislikeColor = disliked ? ContextCompat.getColor(activity, R.color.dislike_active) : neutral;
        h.like.setText(String.valueOf(post.likeCount()));
        h.like.setIconTint(ColorStateList.valueOf(likeColor));
        h.like.setTextColor(likeColor);
        h.dislike.setText(String.valueOf(post.dislikeCount()));
        h.dislike.setIconTint(ColorStateList.valueOf(dislikeColor));
        h.dislike.setTextColor(dislikeColor);
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView avatar, image, delete;
        final TextView name, time, text, pdfName;
        final View pdf;
        final MaterialButton like, dislike, comment;

        Holder(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.postAvatar);
            name = v.findViewById(R.id.postAuthor);
            time = v.findViewById(R.id.postTime);
            text = v.findViewById(R.id.postText);
            image = v.findViewById(R.id.postImage);
            pdf = v.findViewById(R.id.postPdf);
            pdfName = v.findViewById(R.id.postPdfName);
            delete = v.findViewById(R.id.postDelete);
            like = v.findViewById(R.id.likeButton);
            dislike = v.findViewById(R.id.dislikeButton);
            comment = v.findViewById(R.id.commentButton);
        }
    }
}
