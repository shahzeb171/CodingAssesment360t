package com.player.mode;

import com.player.channel.InProcessChannel;
import com.player.core.Player;
import com.player.core.PlayerConfig;
import com.player.dispatcher.MessageDispatcher;

import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

public class SameProcessMode {
    private static final Logger LOGGER = Logger.getLogger(SameProcessMode.class.getName());

    private static final String PLAYER_1_ID = "Player-1";
    private static final String PLAYER_2_ID = "Player-2";
    private static final int MAX_MESSAGES = 10;

    public void run() {
        LOGGER.info("=".repeat(60));
        LOGGER.info("Starting SAME-PROCESS mode");
        LOGGER.info("=".repeat(60));

        MessageDispatcher dispatcher = new MessageDispatcher();
        // Only wait for initiator to complete
        CountDownLatch completionLatch = new CountDownLatch(1);

        try {
            // Create player configurations
            PlayerConfig initiatorConfig = new PlayerConfig(PLAYER_1_ID, true, MAX_MESSAGES);
            PlayerConfig responderConfig = new PlayerConfig(PLAYER_2_ID, false, MAX_MESSAGES);

            // Create channels
            InProcessChannel channel1 = new InProcessChannel(dispatcher, PLAYER_1_ID);
            InProcessChannel channel2 = new InProcessChannel(dispatcher, PLAYER_2_ID);

            // Create players - only initiator uses the latch
            Player player1 = new Player(initiatorConfig, channel1, PLAYER_2_ID, completionLatch);
            Player player2 = new Player(responderConfig, channel2, PLAYER_1_ID, null);

            // Start players
            LOGGER.info("Starting players...");
            player1.start();
            player2.start();

            // Wait for initiator to complete
            LOGGER.info("Waiting for initiator to complete...");
            completionLatch.await();

            // Give a moment for final messages to be processed
            Thread.sleep(100);

            // Shutdown responder explicitly
            LOGGER.info("Shutting down responder...");
            player2.shutdown();

            // Wait for threads to finish
            player1.join();
            player2.join();

            // Shutdown dispatcher
            dispatcher.shutdown();

            // Print summary
            printSummary(player1, player2);

            LOGGER.info("=".repeat(60));
            LOGGER.info("SAME-PROCESS mode completed successfully");
            LOGGER.info("=".repeat(60));

        } catch (InterruptedException e) {
            LOGGER.severe("Execution interrupted");
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.severe("Error in same-process mode: " + e.getMessage());
            e.printStackTrace();
        } finally {
            dispatcher.shutdown();
        }
    }

    private void printSummary(Player player1, Player player2) {
        LOGGER.info("");
        LOGGER.info("Execution Summary:");
        LOGGER.info("-".repeat(60));
        LOGGER.info(String.format("%-15s | Sent: %2d | Received: %2d",
                PLAYER_1_ID, player1.getMessagesSent(), player1.getMessagesReceived()));
        LOGGER.info(String.format("%-15s | Sent: %2d | Received: %2d",
                PLAYER_2_ID, player2.getMessagesSent(), player2.getMessagesReceived()));
        LOGGER.info("-".repeat(60));
    }
}
