package com.example.estudy;

import java.util.Map;

public class user2 {
    private String contact;
    private String edu;
    private String workPlace;
    private String social_links;
    private String homeTown;
    private String current_city;
    private String about_me;
    private Map<String, Boolean> skills;

    // Default constructor for Firebase
    public user2() {
    }

    // Constructor with all fields
    public user2(String contact, String edu, String workPlace, String social_links, String homeTown, String current_city, String about_me) {
        this.contact = contact;
        this.edu = edu;
        this.workPlace = workPlace;
        this.social_links = social_links;
        this.homeTown = homeTown;
        this.current_city = current_city;
        this.about_me = about_me;
    }

    // Getters and Setters for all fields
    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getEdu() {
        return edu;
    }

    public void setEdu(String edu) {
        this.edu = edu;
    }

    public String getWorkPlace() {
        return workPlace;
    }

    public void setWorkPlace(String workPlace) {
        this.workPlace = workPlace;
    }

    public String getSocial_links() {
        return social_links;
    }

    public void setSocial_links(String social_links) {
        this.social_links = social_links;
    }

    public String getHomeTown() {
        return homeTown;
    }

    public void setHomeTown(String homeTown) {
        this.homeTown = homeTown;
    }

    public String getCurrent_city() {
        return current_city;
    }

    public void setCurrent_city(String current_city) {
        this.current_city = current_city;
    }

    public String getAbout_me() {
        return about_me;
    }

    public void setAbout_me(String about_me) {
        this.about_me = about_me;
    }
}
