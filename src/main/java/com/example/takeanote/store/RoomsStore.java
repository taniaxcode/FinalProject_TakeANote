package com.example.takeanote.store;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public final class RoomsStore {

    public static final class Room {
        public final String id;
        public String name;
        public String topic;
        public final String code;
        public final String createdBy;
        public final long createdAt;

        Room(String id, String name, String topic, String code, String createdBy, long createdAt) {
            this.id = id;
            this.name = name;
            this.topic = topic;
            this.code = code;
            this.createdBy = createdBy;
            this.createdAt = createdAt;
        }
    }

    private static final List<Room> rooms = new CopyOnWriteArrayList<>();
    private static final Map<String, Set<String>> membersByRoom = new HashMap<>();

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RND = new SecureRandom();

    private RoomsStore() {}

    public static List<Room> listMyRooms(String userId) {
        // Para MVP: devolvemos todas (o filtra por miembro)
        List<Room> out = new ArrayList<>();
        for (Room r : rooms) {
            Set<String> mem = membersByRoom.getOrDefault(r.id, Set.of());
            if (mem.contains(userId)) out.add(r);
        }
        out.sort(Comparator.comparingLong((Room r) -> r.createdAt).reversed());
        return out;
    }

    public static Room createRoom(String name, String topic, String createdByUserId) {
        String id = UUID.randomUUID().toString();
        String code = uniqueCode(6);
        long now = Instant.now().toEpochMilli();

        Room r = new Room(id, name.trim(), topic.trim(), code, createdByUserId, now);
        rooms.add(r);

        membersByRoom.computeIfAbsent(id, k -> new HashSet<>()).add(createdByUserId);
        return r;
    }

    public static Room joinByCode(String codeInput, String userId) {
        String code = codeInput.trim().toUpperCase();
        Room r = findByCode(code);
        if (r == null) return null;

        membersByRoom.computeIfAbsent(r.id, k -> new HashSet<>()).add(userId);
        return r;
    }

    private static Room findByCode(String code) {
        for (Room r : rooms) {
            if (r.code.equals(code)) return r;
        }
        return null;
    }

    private static String uniqueCode(int len) {
        for (int attempt = 0; attempt < 100; attempt++) {
            String c = randomCode(len);
            if (findByCode(c) == null) return c;
        }
        return UUID.randomUUID().toString().substring(0, len).toUpperCase();
    }

    private static String randomCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) sb.append(CODE_CHARS.charAt(RND.nextInt(CODE_CHARS.length())));
        return sb.toString();
    }

    // Datos demo
    public static void seedIfEmpty(String userId) {
        if (!rooms.isEmpty()) return;
        createRoom("Matemáticas 2º", "Repaso de ejercicios", userId);
        createRoom("PSP – Examen", "Dudas y test", userId);
        createRoom("Interfaces", "JavaFX layouts", userId);
    }
}