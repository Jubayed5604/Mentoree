package com.example.estudy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** One-to-one chat. Messages are stored for both people, as before. */
public class ChatActivity extends BaseActivity {

    private static final String EXTRA_OTHER = "otherEmail";

    public static Intent intent(Context context, String otherEmail) {
        return new Intent(context, ChatActivity.class).putExtra(EXTRA_OTHER, Db.email(otherEmail));
    }

    private String other;
    private final List<Message> messages = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();
    private MessageAdapter adapter;
    private RecyclerView list;
    private TextInputEditText input;
    private View emptyState;
    private DatabaseReference myChat;
    private ChildEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        other = getIntent().getStringExtra(EXTRA_OTHER);
        if (other == null || Db.key(other).equals(Db.key(me))) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat);
        setupToolbar(R.id.toolbar, null);

        TextView title = findViewById(R.id.chatName);
        ImageView avatar = findViewById(R.id.chatAvatar);
        title.setText(other);
        UserCache.get(other, p -> {
            if (!Ui.isEmpty(p.name)) title.setText(p.name);
            Images.avatar(avatar, p.photoUrl);
        });
        findViewById(R.id.chatHeader).setOnClickListener(v -> startActivity(ProfileActivity.intent(this, other)));

        list = findViewById(R.id.messageList);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        list.setLayoutManager(lm);
        adapter = new MessageAdapter();
        list.setAdapter(adapter);
        emptyState = findViewById(R.id.emptyState);

        input = findViewById(R.id.composerInput);
        input.setHint(R.string.write_message);
        findViewById(R.id.myAvatar).setVisibility(View.GONE);
        findViewById(R.id.sendButton).setOnClickListener(v -> send());

        myChat = Db.chat(me, other);
        listener = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                Message m = snapshot.getValue(Message.class);
                if (m == null || m.getMessageContent() == null || m.getSenderEmail() == null) return;
                if (m.getMessageId() == null) m.setMessageId(snapshot.getKey());
                if (!ids.add(m.getMessageId())) return;
                messages.add(m);
                adapter.notifyItemInserted(messages.size() - 1);
                list.scrollToPosition(messages.size() - 1);
                emptyState.setVisibility(View.GONE);
            }

            @Override public void onChildChanged(@NonNull DataSnapshot s, String p) { }
            @Override public void onChildRemoved(@NonNull DataSnapshot s) { }
            @Override public void onChildMoved(@NonNull DataSnapshot s, String p) { }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Ui.snack(ChatActivity.this, getString(R.string.error_generic));
            }
        };
        myChat.addChildEventListener(listener);
        // Show the empty hint only after the first load, so it does not flash before messages arrive.
        myChat.limitToFirst(1).get().addOnSuccessListener(s ->
                emptyState.setVisibility(messages.isEmpty() && !s.exists() ? View.VISIBLE : View.GONE));
    }

    private void send() {
        String text = Ui.text(input);
        if (text.isEmpty()) return;
        String id = myChat.push().getKey();
        if (id == null) return;
        long now = System.currentTimeMillis();
        String label = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(now));
        Message message = new Message(me, text, label, id, now);

        Map<String, Object> updates = new HashMap<>();
        updates.put("Chats/" + Db.key(me) + "/" + Db.key(other) + "/" + id, message);
        updates.put("Chats/" + Db.key(other) + "/" + Db.key(me) + "/" + id, message);
        input.setText("");
        Db.root().updateChildren(updates).addOnFailureListener(e -> {
            input.setText(text);
            Ui.toast(this, R.string.error_message_not_sent);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (myChat != null && listener != null) myChat.removeEventListener(listener);
    }

    private class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.Holder> {
        private static final int MINE = 1, THEIRS = 2;

        @Override
        public int getItemViewType(int position) {
            Message m = messages.get(position);
            return Db.key(m.getSenderEmail()).equals(Db.key(me)) ? MINE : THEIRS;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            int layout = viewType == MINE ? R.layout.item_message_out : R.layout.item_message_in;
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Message m = messages.get(position);
            h.text.setText(m.getMessageContent());
            h.time.setText(m.getCreatedAt() > 0 ? TimeFormat.chat(m.getCreatedAt())
                    : (m.getTimestamp() == null ? "" : m.getTimestamp()));
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView text, time;

            Holder(View v) {
                super(v);
                text = v.findViewById(R.id.messageText);
                time = v.findViewById(R.id.messageTime);
            }
        }
    }
}
