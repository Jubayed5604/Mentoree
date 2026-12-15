package com.example.estudy;

import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

/** Image loading helpers built on Glide. */
public final class Images {

    private Images() {
    }

    /** Returns null for empty values and for the placeholder URLs old versions of the app saved. */
    @Nullable
    public static String cleanUrl(@Nullable String url) {
        if (url == null) return null;
        String trimmed = url.trim();
        if (trimmed.isEmpty() || trimmed.contains("your-storage-url")) return null;
        return trimmed;
    }

    public static void avatar(ImageView view, @Nullable String url) {
        if (!alive(view)) return;
        Glide.with(view)
                .load(cleanUrl(url))
                .placeholder(R.drawable.defaultpic)
                .error(R.drawable.defaultpic)
                .fallback(R.drawable.defaultpic)
                .circleCrop()
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .into(view);
    }

    /** Loads the avatar of the person with this email, using the shared profile cache. */
    public static void avatarFor(ImageView view, @Nullable String email) {
        view.setImageResource(R.drawable.defaultpic);
        if (email == null) return;
        view.setTag(R.id.tag_email, email);
        UserCache.get(email, profile -> {
            if (email.equals(view.getTag(R.id.tag_email))) avatar(view, profile.photoUrl);
        });
    }

    public static void cover(ImageView view, @Nullable String url) {
        if (!alive(view)) return;
        String clean = cleanUrl(url);
        if (clean == null) {
            Glide.with(view).clear(view);
            view.setImageResource(R.drawable.bg_cover);
            return;
        }
        Glide.with(view).load(clean).placeholder(R.drawable.bg_cover).error(R.drawable.bg_cover)
                .centerCrop().into(view);
    }

    public static void photo(ImageView view, @Nullable String url) {
        if (!alive(view)) return;
        Glide.with(view).load(cleanUrl(url)).placeholder(R.color.surface_variant).centerCrop().into(view);
    }

    private static boolean alive(ImageView view) {
        android.content.Context c = view.getContext();
        if (c instanceof android.app.Activity) {
            android.app.Activity a = (android.app.Activity) c;
            return !a.isFinishing() && !a.isDestroyed();
        }
        return true;
    }
}
