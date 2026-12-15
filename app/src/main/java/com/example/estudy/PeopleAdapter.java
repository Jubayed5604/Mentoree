package com.example.estudy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** A list of people with avatar, name and an optional second line. */
public class PeopleAdapter extends RecyclerView.Adapter<PeopleAdapter.Holder> {

    public interface OnPersonClick {
        void onClick(Person person);
    }

    private final List<Person> people = new ArrayList<>();
    private final OnPersonClick onClick;
    private final boolean showTime;

    public PeopleAdapter(OnPersonClick onClick, boolean showTime) {
        this.onClick = onClick;
        this.showTime = showTime;
    }

    public void submit(List<Person> list) {
        people.clear();
        people.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_person, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Person p = people.get(position);
        h.name.setText(Ui.isEmpty(p.name) ? p.email : p.name);
        if (Ui.isEmpty(p.subtitle)) {
            h.subtitle.setVisibility(View.GONE);
        } else {
            h.subtitle.setVisibility(View.VISIBLE);
            h.subtitle.setText(p.subtitle);
        }
        if (showTime && p.time > 0) {
            h.time.setVisibility(View.VISIBLE);
            h.time.setText(TimeFormat.relative(p.time));
        } else {
            h.time.setVisibility(View.GONE);
        }
        Images.avatarFor(h.avatar, p.email);
        h.itemView.setOnClickListener(v -> onClick.onClick(p));
    }

    @Override
    public int getItemCount() {
        return people.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final TextView name, subtitle, time;

        Holder(View v) {
            super(v);
            avatar = v.findViewById(R.id.personAvatar);
            name = v.findViewById(R.id.personName);
            subtitle = v.findViewById(R.id.personSubtitle);
            time = v.findViewById(R.id.personTime);
        }
    }
}
