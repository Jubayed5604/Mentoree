package com.example.estudy;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.google.firebase.storage.FirebaseStorage;

import java.util.HashMap;
import java.util.Map;

/** Like, dislike and delete. Each post is stored twice (feed + author's list), so both copies change together. */
public final class PostActions {

    private PostActions() {
    }

    /** Toggles a like. Liking removes an existing dislike. */
    public static Task<Void> toggleLike(PostModel post, String me) {
        boolean liked = post.likedBy(me);
        return react(post, me, liked ? null : Boolean.TRUE, null);
    }

    /** Toggles a dislike. Disliking removes an existing like. */
    public static Task<Void> toggleDislike(PostModel post, String me) {
        boolean disliked = post.dislikedBy(me);
        return react(post, me, null, disliked ? null : Boolean.TRUE);
    }

    private static Task<Void> react(PostModel post, String me, Boolean like, Boolean dislike) {
        String meKey = Db.key(me);
        String id = post.getPostId();
        Map<String, Object> updates = new HashMap<>();
        for (String base : new String[]{Db.feedPath(id), Db.userPostPath(post.author(), id)}) {
            updates.put(base + "/likes/" + meKey, like);
            updates.put(base + "/dislikes/" + meKey, dislike);
        }
        // Update the local copy right away so the button responds instantly.
        if (like != null) post.getLikes().put(meKey, true); else post.getLikes().remove(meKey);
        if (dislike != null) post.getDislikes().put(meKey, true); else post.getDislikes().remove(meKey);
        return Db.root().updateChildren(updates);
    }

    /** Deletes a post, its comments and its uploaded files. */
    public static Task<Void> delete(PostModel post) {
        String id = post.getPostId();
        FirebaseStorage storage = FirebaseStorage.getInstance();
        if (post.getImagePath() != null) storage.getReference(post.getImagePath()).delete();
        if (post.getPdfPath() != null) storage.getReference(post.getPdfPath()).delete();
        Map<String, Object> updates = new HashMap<>();
        updates.put(Db.feedPath(id), null);
        updates.put(Db.userPostPath(post.author(), id), null);
        updates.put("comments/" + id, null);
        return Db.root().updateChildren(updates);
    }

    public static void openLink(Activity activity, String url) {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Ui.toast(activity, R.string.error_no_app_for_link);
        }
    }
}
