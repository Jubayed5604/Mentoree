package com.example.estudy;

import android.content.Intent;

import androidx.annotation.IdRes;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Screens reachable from the bottom navigation bar: Home, Mentors, Post, Search and Profile.
 * Switching tabs brings an existing screen to the front instead of stacking new copies.
 */
public abstract class TabActivity extends BaseActivity {

    @IdRes
    protected abstract int tabId();

    protected void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(tabId());
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == tabId()) return true;
            Class<?> target;
            if (id == R.id.nav_home) target = HomeActivity.class;
            else if (id == R.id.nav_mentors) target = MentorsActivity.class;
            else if (id == R.id.nav_post) target = MyPostsActivity.class;
            else if (id == R.id.nav_search) target = SearchActivity.class;
            else if (id == R.id.nav_profile) {
                startActivity(ProfileActivity.intent(this, me)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                overridePendingTransition(0, 0);
                return false;
            } else return false;
            Intent intent = new Intent(this, target);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
            overridePendingTransition(0, 0);
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (nav != null && nav.getSelectedItemId() != tabId()) {
            nav.getMenu().findItem(tabId()).setChecked(true);
        }
    }
}
