package com.example.estudy;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers each person's name and photo after the first lookup, so lists no longer fire a
 * database read for every row each time it scrolls into view.
 */
public final class UserCache {

    public static final class Profile {
        public final String email;
        @Nullable public final String name;
        @Nullable public final String photoUrl;
        @Nullable public final String coverUrl;

        Profile(String email, @Nullable String name, @Nullable String photoUrl, @Nullable String coverUrl) {
            this.email = email;
            this.name = name;
            this.photoUrl = photoUrl;
            this.coverUrl = coverUrl;
        }
    }

    public interface Callback {
        void onProfile(@NonNull Profile profile);
    }

    private static final Map<String, Profile> CACHE = new HashMap<>();
    private static final Map<String, List<Callback>> PENDING = new HashMap<>();

    private UserCache() {
    }

    public static void get(String email, Callback callback) {
        if (email == null) return;
        final String key = Db.key(email);
        Profile cached = CACHE.get(key);
        if (cached != null) {
            callback.onProfile(cached);
            return;
        }
        List<Callback> waiting = PENDING.get(key);
        if (waiting != null) {
            waiting.add(callback);
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(callback);
        PENDING.put(key, waiting);

        Db.account(email).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Profile profile = new Profile(Db.email(email),
                        snapshot.child("name").getValue(String.class),
                        Images.cleanUrl(snapshot.child("profilePictureUrl").getValue(String.class)),
                        Images.cleanUrl(snapshot.child("coverPhotoUrl").getValue(String.class)));
                CACHE.put(key, profile);
                deliver(key, profile);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                deliver(key, new Profile(Db.email(email), null, null, null));
            }
        });
    }

    private static void deliver(String key, Profile profile) {
        List<Callback> callbacks = PENDING.remove(key);
        if (callbacks == null) return;
        for (Callback c : callbacks) c.onProfile(profile);
    }

    public static void invalidate(String email) {
        CACHE.remove(Db.key(email));
    }

    public static void clear() {
        CACHE.clear();
    }
}
