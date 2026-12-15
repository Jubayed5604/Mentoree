package com.example.estudy;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Find people by name or by skill. The search index is downloaded once per screen and filtered on
 * the device as you type, instead of re-downloading it on every keystroke.
 */
public class SearchActivity extends TabActivity {

    private TextInputEditText input;
    private ChipGroup modeGroup;
    private LinearProgressIndicator progress;
    private TextView hint;
    private PeopleAdapter adapter;

    private DataSnapshot index;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable runSearch = this::search;

    @Override
    protected int tabId() {
        return R.id.nav_search;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_search);

        input = findViewById(R.id.searchInput);
        modeGroup = findViewById(R.id.modeGroup);
        progress = findViewById(R.id.progress);
        hint = findViewById(R.id.searchHint);

        RecyclerView list = findViewById(R.id.resultsList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PeopleAdapter(p -> startActivity(ProfileActivity.intent(this, p.email)), false);
        list.setAdapter(adapter);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(runSearch);
                handler.postDelayed(runSearch, 250);
            }
        });
        modeGroup.setOnCheckedStateChangeListener((group, ids) -> {
            input.setHint(bySkill() ? R.string.search_hint_skill : R.string.search_hint_name);
            search();
        });

        setupBottomNav();
        loadIndex();
    }

    private boolean bySkill() {
        return modeGroup.getCheckedChipId() == R.id.chipSkill;
    }

    private void loadIndex() {
        progress.setVisibility(View.VISIBLE);
        Db.searchIndex().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progress.setVisibility(View.GONE);
                index = snapshot;
                search();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progress.setVisibility(View.GONE);
                Ui.snack(SearchActivity.this, getString(R.string.error_generic));
            }
        });
    }

    private void search() {
        if (index == null) return;
        String query = Ui.text(input).toLowerCase();
        List<Person> results = bySkill() ? searchSkills(query) : searchNames(query);
        adapter.submit(results);
        if (results.isEmpty()) {
            hint.setVisibility(View.VISIBLE);
            hint.setText(query.isEmpty() ? R.string.search_empty_prompt : R.string.search_no_results);
        } else {
            hint.setVisibility(View.GONE);
        }
    }

    private List<Person> searchNames(String query) {
        Map<String, Person> starts = new LinkedHashMap<>();
        Map<String, Person> contains = new LinkedHashMap<>();
        String myKey = Db.key(me);
        for (DataSnapshot byName : index.getChildren()) {
            if ("Skill".equals(byName.getKey())) continue;
            for (DataSnapshot entry : byName.getChildren()) {
                String name = entry.child("Name").getValue(String.class);
                String email = entry.child("Email").getValue(String.class);
                if (email == null) email = entry.getKey();
                if (name == null || email == null) continue;
                String key = Db.key(email);
                if (key.equals(myKey) || starts.containsKey(key) || contains.containsKey(key)) continue;
                String lower = name.toLowerCase();
                Person p = new Person(name, Db.email(email), Db.email(email));
                if (query.isEmpty() || lower.startsWith(query)) starts.put(key, p);
                else if (lower.contains(query)) contains.put(key, p);
            }
        }
        List<Person> out = new ArrayList<>(starts.values());
        out.addAll(contains.values());
        if (query.isEmpty()) java.util.Collections.sort(out, (a, b) -> a.name.compareToIgnoreCase(b.name));
        return out;
    }

    private List<Person> searchSkills(String query) {
        Map<String, Person> found = new LinkedHashMap<>();
        Map<String, List<String>> skillsByUser = new HashMap<>();
        String myKey = Db.key(me);
        for (DataSnapshot skill : index.child("Skill").getChildren()) {
            String skillName = skill.getKey();
            if (skillName == null) continue;
            if (!query.isEmpty() && !skillName.toLowerCase().contains(query)) continue;
            for (DataSnapshot entry : skill.getChildren()) {
                String email = entry.child("Email").getValue(String.class);
                if (email == null) email = entry.getKey();
                String name = entry.child("Name").getValue(String.class);
                if (email == null) continue;
                // Older versions saved the email in its database-key form ("a@b,com").
                String key = Db.key(Db.email(email));
                if (key.equals(myKey)) continue;
                List<String> skills = skillsByUser.get(key);
                if (skills == null) {
                    skills = new ArrayList<>();
                    skillsByUser.put(key, skills);
                }
                skills.add(skillName);
                found.put(key, new Person(name, Db.email(email), android.text.TextUtils.join(", ", skills)));
            }
        }
        return new ArrayList<>(found.values());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runSearch);
    }
}
