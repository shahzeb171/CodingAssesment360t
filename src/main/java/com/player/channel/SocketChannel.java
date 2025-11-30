package com.player.channel;

import com.player.core.Message;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SocketChannel implements MessageChannel {
    private static final Logger LOGGER = Logger.getLogger(SocketChannel.class.getName());

    private final String playerId;
    private final int localPort;
    private final String remoteHost;
    private final int remotePort;
    private final boolean isServer;

    private ServerSocket serverSocket;
    private Socket clientSocket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread receiverThread;
    private final BlockingQueue<Message> messageQueue;
    private volatile boolean active;

    public SocketChannel(String playerId, int localPort, String remoteHost,
                         int remotePort, boolean isServer) {
        this.playerId = playerId;
        this.localPort = localPort;
        this.remoteHost = remoteHost;
        this.remotePort = remotePort;
        this.isServer = isServer;
        this.messageQueue = new LinkedBlockingQueue<>();
        this.active = false;
    }

    @Override
    public void start() throws Exception {
        if (active) {
            LOGGER.warning("Channel already started for player: " + playerId);
            return;
        }

        if (isServer) {
            startServer();
        } else {
            startClient();
        }

        active = true;
        startReceiverThread();
        LOGGER.info("SocketChannel started for player: " + playerId);
    }

    private void startServer() throws IOException {
        serverSocket = new ServerSocket(localPort);
        LOGGER.info("Player " + playerId + " listening on port " + localPort);

        // Accept connection (blocking)
        clientSocket = serverSocket.accept();
        LOGGER.info("Player " + playerId + " accepted connection from " +
                clientSocket.getInetAddress());

        setupStreams();
    }

    private void startClient() throws IOException, InterruptedException {
        // Retry connection with exponential backoff
        int attempts = 0;
        int maxAttempts = 10;
        long waitTime = 3000;

        while (attempts < maxAttempts) {
            try {
                clientSocket = new Socket(remoteHost, remotePort);
                LOGGER.info("Player " + playerId + " connected to " +
                        remoteHost + ":" + remotePort);
                setupStreams();
                return;
            } catch (IOException e) {
                attempts++;
                if (attempts >= maxAttempts) {
                    throw e;
                }
                LOGGER.info("Connection attempt " + attempts + " failed, retrying...");
                Thread.sleep(waitTime);
                waitTime = Math.min(waitTime * 2, 2000);
            }
        }
    }

    private void setupStreams() throws IOException {
        out = new PrintWriter(clientSocket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
    }

    private void startReceiverThread() {
        receiverThread = new Thread(() -> {
            while (active && !Thread.currentThread().isInterrupted()) {
                try {
                    String line = in.readLine();
                    if (line == null) {
                        // Connection closed
                        LOGGER.info("Connection closed for player: " + playerId);
                        break;
                    }

                    Message message = Message.deserialize(line);
                    messageQueue.put(message);
                    LOGGER.fine("Received message: " + message);

                } catch (IOException e) {
                    if (active) {
                        LOGGER.log(Level.WARNING, "Error reading from socket for player: " + playerId, e);
                    }
                    break;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "Unexpected error in receiver thread", e);
                    break;
                }
            }
            LOGGER.info("Receiver thread exiting for player: " + playerId);
        }, "Receiver-" + playerId);

        receiverThread.setDaemon(true);
        receiverThread.start();
    }

    @Override
    public void send(Message message) throws InterruptedException {
        if (!active) {
            throw new IllegalStateException("Channel is not active");
        }

        if (out == null) {
            throw new IllegalStateException("Output stream not initialized");
        }

        String serialized = message.serialize();
        out.println(serialized);
        LOGGER.fine("Sent message: " + message);
    }

    @Override
    public Message receive() throws InterruptedException {
        if (!active) {
            return null;
        }

        // Poll with timeout to check if receiver thread is still alive
        while (active) {
            Message message = messageQueue.poll(100, TimeUnit.MILLISECONDS);

            if (message != null) {
                return message;
            }

            // Check if receiver thread has died (connection closed)
            if (receiverThread == null || !receiverThread.isAlive()) {
                LOGGER.info("Receiver thread terminated, no more messages for player: " + playerId);
                return null;
            }
        }

        return null;
    }

    @Override
    public void stop() {
        if (!active) {
            return;
        }

        active = false;

        // Interrupt receiver thread
        if (receiverThread != null) {
            receiverThread.interrupt();
        }

        // Close streams and sockets
        closeQuietly(out);
        closeQuietly(in);
        closeQuietly(clientSocket);
        closeQuietly(serverSocket);

        messageQueue.clear();
        LOGGER.info("SocketChannel stopped for player: " + playerId);
    }


    private void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Error closing resource", e);
            }
        }
    }
}