package com.player.core;

import java.io.Serializable;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String content;
    private final String senderId;
    private final String receiverId;
    private final long timestamp;

    public Message(String content, String senderId, String receiverId) {
        this.content = content;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.timestamp = System.currentTimeMillis();
    }

    public String getContent() {
        return content;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String serialize() {
        return senderId + "|" + receiverId + "|" + content;
    }

    public static Message deserialize(String serialized) {
        String[] parts = serialized.split("\\|", 3);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid message format: " + serialized);
        }
        return new Message(parts[2], parts[0], parts[1]);
    }

    @Override
    public String toString() {
        return String.format("Message[from=%s, to=%s, content=%s]",
                senderId, receiverId, content);
    }
}