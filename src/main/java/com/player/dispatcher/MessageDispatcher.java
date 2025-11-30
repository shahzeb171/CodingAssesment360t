package com.player.dispatcher;

import com.player.channel.InProcessChannel;
import com.player.core.Message;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class MessageDispatcher {
    private static final Logger LOGGER = Logger.getLogger(MessageDispatcher.class.getName());

    private final Map<String, InProcessChannel> channels;
    private volatile boolean active;

    public MessageDispatcher() {
        this.channels = new ConcurrentHashMap<>();
        this.active = true;
    }

    public void registerChannel(String playerId, InProcessChannel channel) {
        if (!active) {
            throw new IllegalStateException("Dispatcher is not active");
        }

        channels.put(playerId, channel);
        LOGGER.info("Registered channel for player: " + playerId);
    }

    public void unregisterChannel(String playerId) {
        channels.remove(playerId);
        LOGGER.info("Unregistered channel for player: " + playerId);
    }

    public void dispatch(Message message) throws InterruptedException {
        if (!active) {
            LOGGER.warning("Dispatcher is inactive, message dropped: " + message);
            return;
        }

        String receiverId = message.getReceiverId();
        InProcessChannel targetChannel = channels.get(receiverId);

        if (targetChannel == null) {
            LOGGER.warning("No channel found for receiver: " + receiverId);
            return;
        }

        targetChannel.deliverMessage(message);
        LOGGER.fine("Dispatched message: " + message);
    }

    public void shutdown() {
        active = false;
        channels.clear();
        LOGGER.info("MessageDispatcher shut down");
    }

}