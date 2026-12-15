package com.example.estudy;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.util.HashMap;
import java.util.Map;

/** A post. Field names match the data already stored under posts/Time and posts/Email. */
@IgnoreExtraProperties
public class PostModel {
    private String postId, email, name, text, imagePath, pdfPath, profileUrl, pdfUrl, pdfName;
    private String imageUrl, userEmail;
    private long timestamp;
    private int likesCount;
    private Map<String, Boolean> likes = new HashMap<>();
    private Map<String, Boolean> dislikes = new HashMap<>();

    /** Required by Firebase. */
    public PostModel() {
    }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getPdfUrl() { return pdfUrl; }
    public void setPdfUrl(String pdfUrl) { this.pdfUrl = pdfUrl; }

    public String getPdfName() { return pdfName; }
    public void setPdfName(String pdfName) { this.pdfName = pdfName; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getProfileUrl() { return profileUrl; }
    public void setProfileUrl(String profileUrl) { this.profileUrl = profileUrl; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getPdfPath() { return pdfPath; }
    public void setPdfPath(String pdfPath) { this.pdfPath = pdfPath; }

    public Map<String, Boolean> getLikes() { return likes; }
    public void setLikes(Map<String, Boolean> likes) { this.likes = likes == null ? new HashMap<>() : likes; }

    public Map<String, Boolean> getDislikes() { return dislikes; }
    public void setDislikes(Map<String, Boolean> dislikes) { this.dislikes = dislikes == null ? new HashMap<>() : dislikes; }

    public int getLikesCount() { return likesCount; }
    public void setLikesCount(int likesCount) { this.likesCount = likesCount; }

    /** The author's email; very old posts only filled in one of the two fields. */
    @Exclude
    public String author() {
        return userEmail != null ? userEmail : email;
    }

    @Exclude
    public int likeCount() { return likes == null ? 0 : likes.size(); }

    @Exclude
    public int dislikeCount() { return dislikes == null ? 0 : dislikes.size(); }

    @Exclude
    public boolean likedBy(String email) { return likes != null && likes.containsKey(Db.key(email)); }

    @Exclude
    public boolean dislikedBy(String email) { return dislikes != null && dislikes.containsKey(Db.key(email)); }
}
