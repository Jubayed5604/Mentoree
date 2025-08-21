package com.example.estudy;

public class user3 {
    private String name;
    private String email1, email2;

    public user3() {
        // Default constructor required for Firebase
    }

    public user3(String name, String email1, String email2) {
        this.name = name;
        this.email1 = email1;
        this.email2 = email2;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail1() {
        return email1;
    }

    public void setEmail1(String email) {
        this.email1 = email;
    }
    public String getEmail2() {
        return email2;
    }

    public void setEmail3(String email) {
        this.email2 = email;
    }
}
