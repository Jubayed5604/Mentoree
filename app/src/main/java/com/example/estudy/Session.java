package com.example.estudy;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Keeps track of who is signed in. The signed-in email used to be passed from screen to screen
 * through Intent extras, which crashed the app whenever Android recreated a screen without them.
 */
public final class Session {

    private static final String PREFS = "mentoree_session";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";

    private Session() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void start(Context context, String email, @Nullable String name) {
        prefs(context).edit()
                .putString(KEY_EMAIL, email.trim())
                .putString(KEY_NAME, name)
                .apply();
    }

    /** The signed-in user's email, or null when nobody is signed in. */
    @Nullable
    public static String email(Context context) {
        String email = prefs(context).getString(KEY_EMAIL, null);
        if (email == null) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null && user.getEmail() != null) {
                email = user.getEmail();
                prefs(context).edit().putString(KEY_EMAIL, email).apply();
            }
        }
        return email;
    }

    @Nullable
    public static String name(Context context) {
        return prefs(context).getString(KEY_NAME, null);
    }

    public static void setName(Context context, String name) {
        prefs(context).edit().putString(KEY_NAME, name).apply();
    }

    public static boolean isSignedIn(Context context) {
        return email(context) != null;
    }

    public static void end(Context context) {
        prefs(context).edit().clear().apply();
        FirebaseAuth.getInstance().signOut();
        UserCache.clear();
    }
}
