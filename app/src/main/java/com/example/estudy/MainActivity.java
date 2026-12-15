package com.example.estudy;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

/** Splash screen. Plays the intro clip once, can be skipped with a tap, then opens the app. */
public class MainActivity extends AppCompatActivity {

    private boolean opened = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        VideoView videoView = findViewById(R.id.videoView);
        videoView.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.mentoreesplash2));
        videoView.setOnCompletionListener(mp -> openNext());
        // If the device cannot play the clip, do not leave the user stuck on a blank screen.
        videoView.setOnErrorListener((mp, what, extra) -> {
            openNext();
            return true;
        });
        findViewById(R.id.splashRoot).setOnClickListener(v -> openNext());
        videoView.setOnTouchListener((v, event) -> {
            openNext();
            return true;
        });
        videoView.start();
    }

    private void openNext() {
        if (opened) return;
        opened = true;
        Class<?> next = Session.isSignedIn(this) ? HomeActivity.class : LoginActivity.class;
        startActivity(new Intent(this, next));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
