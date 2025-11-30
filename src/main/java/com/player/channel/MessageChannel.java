package com.player.channel;

import com.player.core.Message;

public interface MessageChannel {

    void send(Message message) throws InterruptedException;

    Message receive() throws InterruptedException;

    void start() throws Exception;

    void stop();
}