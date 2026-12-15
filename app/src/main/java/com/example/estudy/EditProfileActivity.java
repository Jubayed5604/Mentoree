package com.example.estudy;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Edit your details and skills. */
public class EditProfileActivity extends BaseActivity {

    /** Skill key (stored in the database) to its longer description. Keys match older data. */
    private static final Map<String, String> SKILLS = new LinkedHashMap<>();

    static {
        SKILLS.put("Programming Language", "Programming Language (C, C++, Java, Python)");
        SKILLS.put("Data Structures and Algorithms", "Data Structures and Algorithms");
        SKILLS.put("Database Management", "Database Management (SQL, Firebase)");
        SKILLS.put("Web Development", "Web Development (HTML, CSS, JavaScript)");
        SKILLS.put("App Development", "App Development (Android, iOS)");
        SKILLS.put("Machine Learning and AI", "Machine Learning and AI");
        SKILLS.put("Computer Networks", "Computer Networks");
        SKILLS.put("Operating Systems", "Operating Systems");
        SKILLS.put("UI and UX Design", "UI and UX Design");
        SKILLS.put("Cyber Security", "Cyber Security");
        SKILLS.put("Mathematics", "Mathematics");
        SKILLS.put("Physics", "Physics");
        SKILLS.put("English", "English");
        SKILLS.put("Career Guidance", "Career Guidance");
    }

    private TextInputEditText name, about, education, workplace, city, hometown, contact, links;
    private ChipGroup skillGroup;
    private MaterialButton saveButton;
    private LinearProgressIndicator progress;
    private String originalName;
    private final Map<String, Boolean> originalSkills = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (signedOut()) return;
        setContentView(R.layout.activity_edit_profile);
        setupToolbar(R.id.toolbar, getString(R.string.edit_profile));

        name = findViewById(R.id.editName);
        about = findViewById(R.id.editAbout);
        education = findViewById(R.id.editEducation);
        workplace = findViewById(R.id.editWorkplace);
        city = findViewById(R.id.editCity);
        hometown = findViewById(R.id.editHometown);
        contact = findViewById(R.id.editContact);
        links = findViewById(R.id.editLinks);
        skillGroup = findViewById(R.id.skillGroup);
        saveButton = findViewById(R.id.saveButton);
        progress = findViewById(R.id.progress);

        for (String skill : SKILLS.keySet()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_skill_chip, skillGroup, false);
            chip.setText(skill);
            chip.setTag(skill);
            skillGroup.addView(chip);
        }

        saveButton.setOnClickListener(v -> save());
        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        Db.user(me).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                progress.setVisibility(View.GONE);
                DataSnapshot info = snap.child("Information");
                originalName = snap.child("RegistrationPageInformation").child("name").getValue(String.class);
                name.setText(originalName);
                about.setText(str(info, "about_me"));
                education.setText(str(info, "edu"));
                workplace.setText(str(info, "workPlace"));
                city.setText(str(info, "current_city"));
                hometown.setText(str(info, "homeTown"));
                String phone = str(info, "contact");
                if (Ui.isEmpty(phone)) phone = snap.child("RegistrationPageInformation").child("phone").getValue(String.class);
                contact.setText(phone);
                links.setText(str(info, "social_links"));

                for (DataSnapshot skill : snap.child("Skills").getChildren()) {
                    String key = skill.getKey();
                    if (key == null) continue;
                    originalSkills.put(key, true);
                    Chip chip = skillGroup.findViewWithTag(key);
                    if (chip == null) {
                        // A skill not in the current list: keep showing it so it is not lost.
                        chip = (Chip) getLayoutInflater().inflate(R.layout.item_skill_chip, skillGroup, false);
                        chip.setText(key);
                        chip.setTag(key);
                        skillGroup.addView(chip);
                    }
                    chip.setChecked(true);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progress.setVisibility(View.GONE);
                Ui.snack(EditProfileActivity.this, getString(R.string.error_generic));
            }
        });
    }

    private static String str(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        return v == null ? "" : String.valueOf(v);
    }

    private void save() {
        String newName = Ui.text(name);
        if (newName.length() < 2) {
            ((com.google.android.material.textfield.TextInputLayout) findViewById(R.id.editNameLayout))
                    .setError(getString(R.string.error_name_required));
            return;
        }
        Ui.hideKeyboard(this);
        progress.setVisibility(View.VISIBLE);
        saveButton.setEnabled(false);

        String userKey = Db.key(me);
        String base = "Users/" + userKey + "/";
        Map<String, Object> u = new HashMap<>();
        // Update each field on its own so other data under "Information" is not wiped.
        u.put(base + "Information/about_me", Ui.text(about));
        u.put(base + "Information/edu", Ui.text(education));
        u.put(base + "Information/workPlace", Ui.text(workplace));
        u.put(base + "Information/current_city", Ui.text(city));
        u.put(base + "Information/homeTown", Ui.text(hometown));
        u.put(base + "Information/contact", Ui.text(contact));
        u.put(base + "Information/social_links", Ui.text(links));
        u.put(base + "RegistrationPageInformation/name", newName);

        // Keep the name search index in step with the name.
        boolean renamed = originalName != null && !Db.safeKey(originalName).equals(Db.safeKey(newName));
        if (renamed) u.put("SearchALL/" + Db.safeKey(originalName) + "/" + userKey, null);
        u.put("SearchALL/" + Db.safeKey(newName) + "/" + userKey + "/Name", newName);
        u.put("SearchALL/" + Db.safeKey(newName) + "/" + userKey + "/Email", me);

        // Skills: add the checked ones, remove the unchecked ones (the old screen never removed them).
        for (int i = 0; i < skillGroup.getChildCount(); i++) {
            Chip chip = (Chip) skillGroup.getChildAt(i);
            String skill = (String) chip.getTag();
            String skillKey = Db.safeKey(skill);
            if (chip.isChecked()) {
                String description = SKILLS.containsKey(skill) ? SKILLS.get(skill) : skill;
                u.put(base + "Skills/" + skillKey, description);
                u.put("SearchALL/Skill/" + skillKey + "/" + userKey + "/Email", me);
                u.put("SearchALL/Skill/" + skillKey + "/" + userKey + "/Name", newName);
                u.put("SearchALL/Skill/" + skillKey + "/" + userKey + "/skillName", skill);
            } else if (originalSkills.containsKey(skillKey) || originalSkills.containsKey(skill)) {
                u.put(base + "Skills/" + skillKey, null);
                u.put("SearchALL/Skill/" + skillKey + "/" + userKey, null);
            }
        }

        Db.root().updateChildren(u).addOnCompleteListener(task -> {
            progress.setVisibility(View.GONE);
            saveButton.setEnabled(true);
            if (task.isSuccessful()) {
                Session.setName(this, newName);
                UserCache.invalidate(me);
                Ui.toast(this, R.string.profile_saved);
                finish();
            } else {
                Ui.snack(this, getString(R.string.error_generic));
            }
        });
    }
}
