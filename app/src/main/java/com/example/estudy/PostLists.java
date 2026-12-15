package com.example.estudy;

import com.google.firebase.database.DataSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class PostLists {

    private PostLists() {
    }

    /** Reads posts from a snapshot, newest first. */
    static List<PostModel> newestFirst(DataSnapshot snapshot) {
        List<PostModel> list = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            try {
                PostModel post = child.getValue(PostModel.class);
                if (post == null) continue;
                if (post.getPostId() == null) post.setPostId(child.getKey());
                list.add(post);
            } catch (Exception ignored) {
                // Skip a malformed record instead of crashing the whole list.
            }
        }
        Collections.sort(list, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
        return list;
    }
}
