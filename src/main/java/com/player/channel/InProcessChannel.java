package com.player.channel;

import com.player.core.Message;
import com.player.dispatcher.MessageDispatcher;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Logger;

public class InProcessChannel implements MessageChannel {
    private static final Logger LOGGER = Logger.getLogger(InProcessChannel.class.getName());

    private final MessageDispatcher dispatcher;
    private final String playerId;
    private final BlockingQueue<Message> messageQueue;
    private volatile boolean active;

    public InProcessChannel(MessageDispatcher dispatcher, String playerId) {
        this.dispatcher = dispatcher;
        this.playerId = playerId;
        this.messageQueue = new LinkedBlockingQueue<>();
        this.active = false;
    }

    @Override
    public void start() {
        if (active) {
            LOGGER.warning("Channel already started for player: " + playerId);
            return;
        }

        dispatcher.registerChannel(playerId, this);
        active = true;
        LOGGER.info("InProcessChannel started for player: " + playerId);
    }

    @Override
    public void send(Message message) throws InterruptedException {
        if (!active) {
            throw new IllegalStateException("Channel is not active");
        }

        // Route through dispatcher
        dispatcher.dispatch(message);
    }

    @Override
    public Message receive() throws InterruptedException {
        if (!active) {
            throw new IllegalStateException("Channel is not active");
        }

        // Blocking call - waits for message to arrive
        return messageQueue.take();
    }

    public void deliverMessage(Message message) throws InterruptedException {
        if (!active) {
            LOGGER.warning("Cannot deliver to inactive channel: " + playerId);
            return;
        }

        messageQueue.put(message);
    }

    @Override
    public void stop() {
        if (!active) {
            return;
        }

        active = false;
        dispatcher.unregisterChannel(playerId);
        messageQueue.clear();
        LOGGER.info("InProcessChannel stopped for player: " + playerId);
    }


}