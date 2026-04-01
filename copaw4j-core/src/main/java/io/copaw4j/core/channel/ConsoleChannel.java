package io.copaw4j.core.channel;

import io.copaw4j.core.model.ConsoleConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

/**
 * Console channel implementation for terminal I/O.
 */
@Slf4j
@Component
public class ConsoleChannel implements Channel {

    private final String name = "console";
    private ConsoleConfig config;
    private ChannelCallback callback;
    private boolean running = false;
    private Thread inputThread;

    public void configure(ConsoleConfig config) {
        this.config = config;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isEnabled() {
        return config != null && config.isEnabled();
    }

    @Override
    public void start() throws Exception {
        if (!isEnabled()) {
            log.info("Console channel is disabled");
            return;
        }

        // Start console input listener
        running = true;
        inputThread = new Thread(() -> {
            try (Scanner scanner = new Scanner(System.in)) {
                while (running && scanner.hasNextLine()) {
                    String line = scanner.nextLine();
                    if (!line.isEmpty()) {
                        ChannelMessage message = new ChannelMessage();
                        message.setChannelName(name);
                        message.setUserId("console-user");
                        message.setSessionId("console-session");
                        message.setContent(line);
                        message.setContentType("text");
                        message.setRawMessage(line);

                        if (callback != null) {
                            callback.onMessage(message);
                        }
                    }
                }
            }
        }, "console-input-listener");
        inputThread.setDaemon(true);
        inputThread.start();

        log.info("Console channel started");
    }

    @Override
    public void stop() throws Exception {
        running = false;
        if (inputThread != null) {
            inputThread.interrupt();
        }
        log.info("Console channel stopped");
    }

    @Override
    public CompletableFuture<Void> sendText(String userId, String sessionId, String text) {
        return CompletableFuture.runAsync(() -> {
            System.out.println(text);
        });
    }

    @Override
    public CompletableFuture<Void> sendMessage(String userId, String sessionId, Object message) {
        return sendText(userId, sessionId, message.toString());
    }

    @Override
    public void onMessage(ChannelMessage message, ChannelCallback callback) {
        this.callback = callback;
        log.info("Console message received: {}", message.getContent());

        if (callback != null) {
            callback.onMessage(message);
        }
    }
}