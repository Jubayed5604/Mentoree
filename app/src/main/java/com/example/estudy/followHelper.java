package com.example.estudy;

public class followHelper {
    // Declare followers field as static to persist across different instances
    public static int followers = 0;

    // Setter method to update followers count
    public void setFollowers(int followers) {
        this.followers = followers;
    }

    // Getter method to retrieve followers count
    public int getFollowers(){
        return followers;
    }
}
