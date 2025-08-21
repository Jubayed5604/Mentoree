package com.example.estudy;

import java.util.HashMap;
import java.util.Map;

public class PostModel {
    private String postId, email, name, text, imagePath, pdfPath, profileUrl, pdfUrl;
    private String imageUrl, userEmail;
    private long timestamp;
    private int likesCount;
    private int dislikesCount;
    private Map<String, Boolean> likes;
    private Map<String, Boolean> dislikes;

    // Default constructor required for Firebase
    public PostModel() {}

    public PostModel(String postId, String profileUrl, String email, String name, String text,
                     String imageUrl, String pdfUrl, long timestamp, String userEmail,
                     String imagePath, String pdfPath,Map<String, Boolean> likes,Map<String, Boolean> dislikes,int likesCount) {
        this.postId = postId;
        this.profileUrl = profileUrl;
        this.email = email;
        this.name = name;
        this.text = text;
        this.imageUrl = imageUrl;
        this.pdfUrl = pdfUrl;
        this.timestamp = timestamp;
        this.userEmail = userEmail;
        this.imagePath = imagePath;
        this.pdfPath = pdfPath;
        this.likes=likes;
        this.dislikes=dislikes;
        this.likesCount=likesCount;
    }

    // Getters and Setters

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getPdfUrl() {
        return pdfUrl;
    }

    public void setPdfUrl(String pdfUrl) {
        this.pdfUrl = pdfUrl;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getProfileUrl() {
        return profileUrl;
    }

    public void setProfileUrl(String profileUrl) {
        this.profileUrl = profileUrl;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getPdfPath() {
        return pdfPath;
    }

    public void setPdfPath(String pdfPath) {
        this.pdfPath = pdfPath;
    }

    public Map<String, Boolean> getLikes() {
        return likes;
    }

    public void setLikes(Map<String, Boolean> likes) {
        this.likes = likes;
    }

    public Map<String, Boolean> getDislikes() {
        return dislikes;
    }

    public void setDislikes(Map<String, Boolean> dislikes) {
        this.dislikes = dislikes;
    }
    // Utility method to get like count




    public int getLikesCount() {
        return likesCount;
    }

    public void setLikesCount(int likesCount) {
        this.likesCount = likesCount;
    }
}