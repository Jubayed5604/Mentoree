package com.example.estudy;

import java.util.HashMap;
import java.util.Map;

public class EditProfileMemberClass {
    private Map<String, String> skills;

    public EditProfileMemberClass() {
        this.skills = new HashMap<>();
    }

    // Add or update a skill
    public void setSkill(String skillName, String skillDescription) {
        skills.put(skillName, skillDescription);
    }

    // Retrieve a skill by name
    public String getSkill(String skillName) {
        return skills.get(skillName);
    }

    // Get all skills
    public Map<String, String> getAllSkills() {
        return skills;
    }

    // Remove a skill
    public void removeSkill(String skillName) {
        skills.remove(skillName);
    }
}
