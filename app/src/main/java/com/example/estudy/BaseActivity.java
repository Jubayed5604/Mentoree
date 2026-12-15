package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

/**
 * Base for every screen that needs a signed-in user. If the session is gone (for example after
 * signing out on another screen) the user is sent back to the login screen instead of crashing.
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected String me;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        me = Session.email(this);
        if (me == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    /** True when onCreate already redirected to login and the subclass should stop. */
    protected boolean signedOut() {
        return me == null;
    }

    /** Sets up a toolbar with a back arrow. */
    protected MaterialToolbar setupToolbar(int toolbarId, @Nullable CharSequence title) {
        MaterialToolbar toolbar = findViewById(toolbarId);
        if (title != null) toolbar.setTitle(title);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        return toolbar;
    }
}
