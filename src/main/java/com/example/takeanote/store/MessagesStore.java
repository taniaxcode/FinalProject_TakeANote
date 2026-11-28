package com.example.takeanote.store;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class MessagesStore {

    private static final Map<String, List<Message>> byRoom = new HashMap<>();

    private MessagesStore() {}

    public static List<Message> getMessages(String roomId) {
        return byRoom.computeIfAbsent(roomId, k -> new ArrayList<>());
    }

    public static void addMessage(String roomId, String userDisplay, String text) {
        getMessages(roomId).add(new Message(userDisplay, text, Instant.now().toEpochMilli()));
        // límite simple para MVP: últimos 200
        List<Message> list = getMessages(roomId);
        if (list.size() > 200) list.remove(0);
    }

    public record Message(String user, String body, long ts) {
        public String format() {
            String time = DateTimeFormatter.ofPattern("HH:mm")
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.ofEpochMilli(ts));
            return time + "  " + user + ": " + body;
        }
    }
}