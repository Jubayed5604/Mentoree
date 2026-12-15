package com.example.estudy;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/** The people you follow as mentors. Updates live when you add or remove one. */
public class MentorsActivity extends TabActivity {

    private PeopleAdapter adapter;
    private TextView countView;
    private View emptyState;
    private ValueEventListener listener;

    @Override
    protected int tabId() {
        return R.id.nav_mentors;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_mentors);

        countView = findViewById(R.id.mentorCount);
        emptyState = findViewById(R.id.emptyState);
        findViewById(R.id.findMentorsButton).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, SearchActivity.class)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)));

        RecyclerView list = findViewById(R.id.mentorList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PeopleAdapter(p -> startActivity(ProfileActivity.intent(this, p.email)), false);
        list.setAdapter(adapter);

        setupBottomNav();

        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Person> mentors = Mentors.fromSnapshot(snapshot);
                adapter.submit(mentors);
                countView.setText(getResources().getQuantityString(R.plurals.mentor_count, mentors.size(), mentors.size()));
                emptyState.setVisibility(mentors.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(MentorsActivity.this, getString(R.string.error_generic));
            }
        };
        Db.mentorsOf(me).addValueEventListener(listener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null && me != null) Db.mentorsOf(me).removeEventListener(listener);
    }
}
