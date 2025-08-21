package com.example.estudy;

public class MentorItemModel {
    private String name;
    private String MentorEmail, userEmail;

    public MentorItemModel(String name, String MentorEmail, String userEmail) {
        this.name = name;
        this.MentorEmail = MentorEmail;
        this.userEmail = userEmail;
    }

    public String getName() {
        return name;
    }

    public String getMentorEmailEmail() {
        return MentorEmail;
    }
    public String getUserEmail() {
        return userEmail;
    }
}
