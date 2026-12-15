package com.example.estudy;

import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mentor list helpers. Data layout (unchanged): Mentors/{me}/{mentor name}/{mentor email key}
 * holding "Name" and "Email".
 */
public final class Mentors {

    private Mentors() {
    }

    public static List<Person> fromSnapshot(DataSnapshot mentorsOfUser) {
        List<Person> list = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (DataSnapshot byName : mentorsOfUser.getChildren()) {
            for (DataSnapshot entry : byName.getChildren()) {
                String name = entry.child("Name").getValue(String.class);
                String email = entry.child("Email").getValue(String.class);
                if (email == null) email = Db.email(entry.getKey());
                if (name == null || email == null) continue;
                if (seen.add(Db.key(email))) list.add(new Person(name, Db.email(email), null));
            }
        }
        java.util.Collections.sort(list, (a, b) -> a.name.compareToIgnoreCase(b.name));
        return list;
    }

    public static boolean contains(DataSnapshot mentorsOfUser, String email) {
        String key = Db.key(email);
        for (DataSnapshot byName : mentorsOfUser.getChildren()) {
            if (byName.hasChild(key) && byName.child(key).hasChild("Name")) return true;
        }
        return false;
    }

    public static Task<Void> add(String me, String mentorName, String mentorEmail) {
        String name = Ui.isEmpty(mentorName) ? Db.email(mentorEmail) : mentorName;
        Map<String, Object> value = new HashMap<>();
        value.put("Name", name);
        value.put("Email", Db.email(mentorEmail));
        return Db.mentor(me, name, mentorEmail).setValue(value);
    }

    /** Removes the mentor under every name it may have been saved with. */
    public static Task<Void> remove(String me, String mentorEmail) {
        String key = Db.key(mentorEmail);
        return Db.mentorsOf(me).get().continueWithTask(t -> {
            Map<String, Object> updates = new HashMap<>();
            if (t.isSuccessful() && t.getResult() != null) {
                for (DataSnapshot byName : t.getResult().getChildren()) {
                    if (byName.hasChild(key)) updates.put(byName.getKey() + "/" + key, null);
                }
            }
            return Db.mentorsOf(me).updateChildren(updates);
        });
    }
}
