package com.player.mode;

import com.player.channel.SocketChannel;
import com.player.core.Player;
import com.player.core.PlayerConfig;

import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

public class SeparateProcessMode {
    private static final Logger LOGGER = Logger.getLogger(SeparateProcessMode.class.getName());

    private static final int PORT_2 = 9002;
    private static final String HOST = "localhost";
    private static final int MAX_MESSAGES = 10;

    public void run(String playerId) {
        LOGGER.info("=".repeat(60));
        LOGGER.info("Starting SEPARATE-PROCESS mode for " + playerId);
        LOGGER.info("Process ID: " + ProcessHandle.current().pid());
        LOGGER.info("=".repeat(60));

        try {
            Player player;

            if ("Player-1".equals(playerId)) {
                // Player-1: Initiator, CLIENT - connects to Player-2
                CountDownLatch completionLatch = new CountDownLatch(1);
                PlayerConfig config = new PlayerConfig(playerId, true, MAX_MESSAGES);
                SocketChannel channel = new SocketChannel(
                        playerId,
                        0,           // local port (not used for client)
                        HOST,        // remote host
                        PORT_2,      // remote port to connect to
                        false        // is CLIENT
                );
                player = new Player(config, channel, "Player-2", completionLatch);

                // Start player
                LOGGER.info("Starting player...");
                player.start();

                // Wait for initiator to complete
                LOGGER.info("Waiting for initiator to complete...");
                completionLatch.await();
                player.join();

            } else if ("Player-2".equals(playerId)) {
                // Player-2: Responder, SERVER - listens on PORT_2
                PlayerConfig config = new PlayerConfig(playerId, false, MAX_MESSAGES);
                SocketChannel channel = new SocketChannel(
                        playerId,
                        PORT_2,      // local port (server)
                        null,        // remote host (not needed for server)
                        0,           // remote port (not needed for server)
                        true         // is SERVER
                );
                player = new Player(config, channel, "Player-1", null);

                // Start player
                LOGGER.info("Starting player...");
                player.start();

                // Player-2 runs until connection closes
                LOGGER.info("Responder running...");
                player.join();

            } else {
                throw new IllegalArgumentException("Invalid player ID: " + playerId);
            }

            // Print summary
            printSummary(player);

            LOGGER.info("=".repeat(60));
            LOGGER.info("SEPARATE-PROCESS mode completed for " + playerId);
            LOGGER.info("=".repeat(60));

            // Explicit exit to ensure JVM terminates
            System.exit(0);

        } catch (InterruptedException e) {
            LOGGER.severe("Execution interrupted");
            Thread.currentThread().interrupt();
            System.exit(1);
        } catch (Exception e) {
            LOGGER.severe("Error in separate-process mode: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private void printSummary(Player player) {
        LOGGER.info("");
        LOGGER.info("Execution Summary:");
        LOGGER.info("-".repeat(60));
        LOGGER.info(String.format("Messages Sent: %d", player.getMessagesSent()));
        LOGGER.info(String.format("Messages Received: %d", player.getMessagesReceived()));
        LOGGER.info("-".repeat(60));
    }
}