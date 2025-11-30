package com.player.core;

import com.player.channel.MessageChannel;
import com.player.core.utils.RandomQnA;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Player implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Player.class.getName());

    private final PlayerConfig config;
    private final MessageChannel channel;
    private final String targetPlayerId;
    private final CountDownLatch completionLatch;

    private final AtomicInteger messagesSent;
    private final AtomicInteger messagesReceived;
    private volatile boolean running;
    private Thread playerThread;

    public Player(PlayerConfig config, MessageChannel channel,
                  String targetPlayerId, CountDownLatch completionLatch) {
        this.config = config;
        this.channel = channel;
        this.targetPlayerId = targetPlayerId;
        this.completionLatch = completionLatch;
        this.messagesSent = new AtomicInteger(0);
        this.messagesReceived = new AtomicInteger(0);
        this.running = false;
    }

    public void start() {
        if (running) {
            LOGGER.warning("Player " + config.getPlayerId() + " already running");
            return;
        }

        try {
            channel.start();
            running = true;

            playerThread = new Thread(this, "Player-" + config.getPlayerId());
            playerThread.start();

            LOGGER.info("Player " + config.getPlayerId() + " started");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to start player " + config.getPlayerId(), e);
            throw new RuntimeException("Failed to start player", e);
        }
    }

    @Override
    public void run() {
        try {
            if (config.isInitiator()) {
                runInitiator();
            } else {
                runResponder();
            }
        } catch (InterruptedException e) {
            LOGGER.info("Player " + config.getPlayerId() + " interrupted");
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error in player " + config.getPlayerId(), e);
            e.printStackTrace(); // Print full stack trace
        } finally {
            shutdown();
        }
    }

    private void runInitiator() throws InterruptedException {
        LOGGER.info("Player " + config.getPlayerId() + " running as INITIATOR");

        // Send first question
        sendQuestion();

        // Process responses and send next question until stop condition met
        while (running && hasReachedStopCondition()) {
            Message receivedMsg = channel.receive();
            handleReceivedAnswer(receivedMsg);

            // Send next question if not reached stop condition
            if (hasReachedStopCondition()) {
                sendQuestion();
            }
        }

        LOGGER.info("Player " + config.getPlayerId() + " reached stop condition: " +
                "sent=" + messagesSent.get() + ", received=" + messagesReceived.get());
    }

    private void runResponder() throws InterruptedException {
        LOGGER.info("Player " + config.getPlayerId() + " running as RESPONDER");

        while (running) {
            try {
                Message receivedMsg = channel.receive();
                if (receivedMsg == null) {
                    // Channel closed or no more messages
                    LOGGER.info("No more messages, responder exiting");
                    break;
                }
                handleReceivedQuestion(receivedMsg);
            } catch (InterruptedException e) {
                if (!running) {
                    break; // Expected during shutdown
                }
                // Channel might be closed, exit gracefully
                LOGGER.info("Responder interrupted, exiting");
                break;
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error handling message in responder", e);
                break;
            }
        }
    }

    private void handleReceivedAnswer(Message message) {
        messagesReceived.incrementAndGet();
    }

    private void handleReceivedQuestion(Message message) throws InterruptedException {
        messagesReceived.incrementAndGet();

        // Send response in format: "question-(counter)-answer"
        String question = message.getContent();
        String answer = RandomQnA.getRandomAnswer();
        String responseContent = question + "-(" + messagesSent.get() + ")-" + answer;

        sendAnswer(responseContent);
    }

    private void sendQuestion() throws InterruptedException {
        String question = RandomQnA.getRandomQuestion();
        messagesSent.incrementAndGet();

        Message message = new Message(question, config.getPlayerId(), targetPlayerId);
        channel.send(message);

        // Log only the question
        LOGGER.info(config.getPlayerId() + ": " + question);
    }

    private void sendAnswer(String content) throws InterruptedException {
        messagesSent.incrementAndGet();

        Message message = new Message(content, config.getPlayerId(), targetPlayerId);
        channel.send(message);

        // Log only the answer
        LOGGER.info(config.getPlayerId() + ": " + content);
    }

    private boolean hasReachedStopCondition() {
        if (!config.isInitiator()) {
            return true;
        }

        return messagesSent.get() < config.getMaxMessages() ||
                messagesReceived.get() < config.getMaxMessages();
    }

    /**
     * Gracefully shuts down the player.
     */
    public void shutdown() {
        if (!running) {
            return;
        }

        running = false;

        LOGGER.info(String.format("Player %s shutting down - Sent: %d, Received: %d",
                config.getPlayerId(), messagesSent.get(), messagesReceived.get()));

        // Stop communication channel
        if (channel != null) {
            channel.stop();
        }

        // Interrupt the player thread if it's blocked on receive()
        if (playerThread != null && playerThread.isAlive()) {
            playerThread.interrupt();
        }

        // Signal completion
        if (completionLatch != null) {
            completionLatch.countDown();
        }
    }

    public void join() throws InterruptedException {
        if (playerThread != null) {
            playerThread.join();
        }
    }

    public int getMessagesSent() {
        return messagesSent.get();
    }

    public int getMessagesReceived() {
        return messagesReceived.get();
    }
}