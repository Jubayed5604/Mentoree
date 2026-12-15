package com.example.estudy;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Your conversations, most recent first, with the last message. Replaces the empty
 * "Notification" screen behind the bell icon.
 */
public class InboxActivity extends BaseActivity {

    private PeopleAdapter adapter;
    private View emptyState;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_inbox);
        setupToolbar(R.id.toolbar, getString(R.string.inbox_title));

        emptyState = findViewById(R.id.emptyState);
        RecyclerView list = findViewById(R.id.conversationList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PeopleAdapter(p -> startActivity(ChatActivity.intent(this, p.email)), true);
        list.setAdapter(adapter);

        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Person> conversations = new ArrayList<>();
                List<long[]> order = new ArrayList<>();
                for (DataSnapshot chat : snapshot.getChildren()) {
                    String otherEmail = Db.email(chat.getKey());
                    Message last = null;
                    long lastTime = 0;
                    int index = 0;
                    for (DataSnapshot m : chat.getChildren()) {
                        Message msg = m.getValue(Message.class);
                        if (msg == null) continue;
                        last = msg;
                        // Push keys are in time order; older messages have no createdAt.
                        lastTime = msg.getCreatedAt() > 0 ? msg.getCreatedAt() : index;
                        index++;
                    }
                    if (last == null) continue;
                    String prefix = last.getSenderEmail() != null
                            && Db.key(last.getSenderEmail()).equals(Db.key(me)) ? getString(R.string.you_prefix) : "";
                    conversations.add(new Person(null, otherEmail, prefix + last.getMessageContent(),
                            last.getCreatedAt()));
                    order.add(new long[]{lastTime, conversations.size() - 1});
                }
                Collections.sort(order, (a, b) -> Long.compare(b[0], a[0]));
                List<Person> sorted = new ArrayList<>();
                for (long[] o : order) sorted.add(conversations.get((int) o[1]));
                fillNames(sorted);
                emptyState.setVisibility(sorted.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(InboxActivity.this, getString(R.string.error_generic));
            }
        };
        Db.chatsOf(me).addValueEventListener(listener);
    }

    /** Looks up each person's name, then shows the list. */
    private void fillNames(List<Person> people) {
        if (people.isEmpty()) {
            adapter.submit(people);
            return;
        }
        Person[] named = new Person[people.size()];
        int[] remaining = {people.size()};
        for (int i = 0; i < people.size(); i++) {
            final int pos = i;
            Person p = people.get(i);
            UserCache.get(p.email, profile -> {
                named[pos] = new Person(profile.name, p.email, p.subtitle, p.time);
                if (--remaining[0] == 0) {
                    List<Person> out = new ArrayList<>();
                    Collections.addAll(out, named);
                    adapter.submit(out);
                }
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null && me != null) Db.chatsOf(me).removeEventListener(listener);
    }
}
