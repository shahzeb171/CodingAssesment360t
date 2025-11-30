package com.player;

import com.player.mode.SameProcessMode;
import com.player.mode.SeparateProcessMode;

import java.util.logging.*;

public class Main {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        setupLogging();

        if (args.length == 0) {
            printUsage();
            System.exit(1);
        }

        String mode = args[0];

        try {
            switch (mode) {
                case "same-process":
                    runSameProcess();
                    break;

                case "separate-process":
                    if (args.length < 2) {
                        LOGGER.severe("Player ID required for separate-process mode");
                        printUsage();
                        System.exit(1);
                    }
                    runSeparateProcess(args[1]);
                    break;

                default:
                    LOGGER.severe("Unknown mode: " + mode);
                    printUsage();
                    System.exit(1);
            }
        } catch (Exception e) {
            LOGGER.severe("Fatal error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void runSameProcess() {
        SameProcessMode mode = new SameProcessMode();
        mode.run();
    }

    private static void runSeparateProcess(String playerId) {
        SeparateProcessMode mode = new SeparateProcessMode();
        mode.run(playerId);
    }

    private static void printUsage() {
        System.err.println("\nUsage:");
        System.err.println("  Same-process mode:");
        System.err.println("    java -jar player-communication.jar same-process");
        System.err.println();
        System.err.println("  Separate-process mode:");
        System.err.println("    Terminal 1: java -jar player-communication.jar separate-process Player-1");
        System.err.println("    Terminal 2: java -jar player-communication.jar separate-process Player-2");
        System.err.println();
    }

    private static void setupLogging() {
        Logger rootLogger = Logger.getLogger("");

        // Remove default handlers
        for (var handler : rootLogger.getHandlers()) {
            rootLogger.removeHandler(handler);
        }

        // Add custom console handler with simple formatter
        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.INFO);
        handler.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord record) {
                return record.getMessage() + "\n";
            }
        });
        rootLogger.addHandler(handler);
        rootLogger.setLevel(Level.INFO);
    }
}