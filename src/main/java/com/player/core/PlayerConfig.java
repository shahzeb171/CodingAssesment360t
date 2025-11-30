package com.player.core;

public class PlayerConfig {
    private final String playerId;
    private final boolean isInitiator;
    private final int maxMessages;

    public PlayerConfig(String playerId, boolean isInitiator, int maxMessages) {
        if (playerId == null || playerId.trim().isEmpty()) {
            throw new IllegalArgumentException("Player ID cannot be null or empty");
        }
        if (maxMessages <= 0) {
            throw new IllegalArgumentException("Max messages must be positive");
        }

        this.playerId = playerId;
        this.isInitiator = isInitiator;
        this.maxMessages = maxMessages;
    }

    public String getPlayerId() {
        return playerId;
    }

    public boolean isInitiator() {
        return isInitiator;
    }

    public int getMaxMessages() {
        return maxMessages;
    }

    @Override
    public String toString() {
        return String.format("PlayerConfig[id=%s, initiator=%b, maxMessages=%d]",
                playerId, isInitiator, maxMessages);
    }
}