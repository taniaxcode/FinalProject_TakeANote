package com.example.takeanote;

import com.example.takeanote.model.User;

public final class DemoMode {

    public static final String EMAIL = "demo@takeanote.local";
    public static final String PASSWORD = "demo2026";

    private DemoMode() {
    }

    public static boolean isEnabled() {
        return Boolean.getBoolean("takeanote.demo")
                || Boolean.parseBoolean(System.getenv("TAKEANOTE_DEMO_MODE"));
    }

    public static User authenticate(String email, String password) {
        if (!isEnabled()
                || email == null
                || password == null
                || !EMAIL.equalsIgnoreCase(email.trim())
                || !PASSWORD.equals(password)) {
            return null;
        }

        return new User(1, "Demo TakeANote", EMAIL);
    }
}
