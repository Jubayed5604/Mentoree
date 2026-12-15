package com.example.estudy;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/** The home feed: everyone's latest posts, newest first. */
public class HomeActivity extends TabActivity {

    private static final int FEED_SIZE = 200;

    private PostAdapter adapter;
    private SwipeRefreshLayout refresh;
    private View emptyState;
    private Query feedQuery;
    private ValueEventListener feedListener;

    @Override
    protected int tabId() {
        return R.id.nav_home;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_home);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_inbox) {
                startActivity(new Intent(this, InboxActivity.class));
                return true;
            }
            return false;
        });

        RecyclerView list = findViewById(R.id.feedList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(this, me);
        list.setAdapter(new ConcatAdapter(new ComposerHeader(), adapter));

        emptyState = findViewById(R.id.emptyState);
        refresh = findViewById(R.id.refresh);
        refresh.setColorSchemeResources(R.color.brand_primary);
        refresh.setOnRefreshListener(this::listen);

        setupBottomNav();
        listen();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                new MaterialAlertDialogBuilder(HomeActivity.this)
                        .setMessage(R.string.exit_confirm)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.exit, (d, w) -> finishAffinity())
                        .show();
            }
        });
    }

    private void listen() {
        if (feedQuery != null && feedListener != null) feedQuery.removeEventListener(feedListener);
        refresh.setRefreshing(true);
        feedQuery = Db.feed().limitToLast(FEED_SIZE);
        feedListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<PostModel> posts = PostLists.newestFirst(snapshot);
                adapter.submit(posts);
                emptyState.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
                refresh.setRefreshing(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                refresh.setRefreshing(false);
                Ui.snack(HomeActivity.this, getString(R.string.error_load_posts));
            }
        };
        feedQuery.addValueEventListener(feedListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (feedQuery != null && feedListener != null) feedQuery.removeEventListener(feedListener);
    }

    /** The "What do you want to share?" card at the top of the feed. */
    private class ComposerHeader extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_feed_composer, parent, false);
            return new RecyclerView.ViewHolder(v) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            View v = holder.itemView;
            ImageView avatar = v.findViewById(R.id.composerAvatar);
            Images.avatarFor(avatar, me);
            TextView prompt = v.findViewById(R.id.composerPrompt);
            String name = Session.name(HomeActivity.this);
            prompt.setText(Ui.isEmpty(name) ? getString(R.string.composer_prompt)
                    : getString(R.string.composer_prompt_named, name.trim().split(" ")[0]));
            v.setOnClickListener(x -> startActivity(new Intent(HomeActivity.this, MyPostsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)));
        }

        @Override
        public int getItemCount() {
            return 1;
        }
    }
}
