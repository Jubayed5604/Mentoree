package com.example.estudy;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

/**
 * One place for every Realtime Database path the app uses. The layout of the database is kept
 * exactly as before so existing users, posts, mentors and chats keep working.
 */
public final class Db {

    private Db() {
    }

    /**
     * Firebase keys cannot contain '.', so emails are stored with ',' instead. Letter case is kept
     * exactly as before so accounts created by older versions still match their data.
     */
    public static String key(String email) {
        return email == null ? "" : email.trim().replace(".", ",");
    }

    /** Turns a database key (or an already plain email) back into an email address. */
    public static String email(String keyOrEmail) {
        return keyOrEmail == null ? null : keyOrEmail.trim().replace(",", ".");
    }

    /** Makes free text (such as a person's name) safe to use as a database key. */
    public static String safeKey(String text) {
        if (text == null) return "_";
        String cleaned = text.trim().replaceAll("[.#$\\[\\]/]", "_");
        return cleaned.isEmpty() ? "_" : cleaned;
    }

    public static DatabaseReference root() {
        return FirebaseDatabase.getInstance().getReference();
    }

    public static DatabaseReference user(String email) {
        return root().child("Users").child(key(email));
    }

    public static DatabaseReference account(String email) {
        return user(email).child("RegistrationPageInformation");
    }

    public static DatabaseReference info(String email) {
        return user(email).child("Information");
    }

    public static DatabaseReference skills(String email) {
        return user(email).child("Skills");
    }

    public static DatabaseReference searchIndex() {
        return root().child("SearchALL");
    }

    public static DatabaseReference skillIndex() {
        return searchIndex().child("Skill");
    }

    public static DatabaseReference feed() {
        return root().child("posts").child("Time");
    }

    public static DatabaseReference postsBy(String email) {
        return root().child("posts").child("Email").child(key(email));
    }

    public static DatabaseReference comments(String postId) {
        return root().child("comments").child(postId);
    }

    public static DatabaseReference mentorsOf(String email) {
        return root().child("Mentors").child(key(email));
    }

    public static DatabaseReference mentor(String ownEmail, String mentorName, String mentorEmail) {
        return mentorsOf(ownEmail).child(safeKey(mentorName)).child(key(mentorEmail));
    }

    public static DatabaseReference chatsOf(String email) {
        return root().child("Chats").child(key(email));
    }

    public static DatabaseReference chat(String ownEmail, String otherEmail) {
        return chatsOf(ownEmail).child(key(otherEmail));
    }

    /** Paths used inside a multi-path update on {@link #root()}. */
    public static String feedPath(String postId) {
        return "posts/Time/" + postId;
    }

    public static String userPostPath(String ownerEmail, String postId) {
        return "posts/Email/" + key(ownerEmail) + "/" + postId;
    }
}
