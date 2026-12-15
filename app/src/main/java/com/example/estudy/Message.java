package com.example.estudy;

import com.google.firebase.database.IgnoreExtraProperties;

/**
 * A chat message. Older messages only have a text "timestamp" such as "10:42 AM"; new ones also
 * store "createdAt" in milliseconds so they can show the date and be sorted.
 */
@IgnoreExtraProperties
public class Message {
    private String senderEmail;
    private String messageContent;
    private String timestamp;
    private String messageId;
    private long createdAt;

    public Message() {
    }

    public Message(String senderEmail, String messageContent, String timestamp, String messageId, long createdAt) {
        this.senderEmail = senderEmail;
        this.messageContent = messageContent;
        this.timestamp = timestamp;
        this.messageId = messageId;
        this.createdAt = createdAt;
    }

    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }
    public String getMessageContent() { return messageContent; }
    public void setMessageContent(String messageContent) { this.messageContent = messageContent; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
