package com.example.takeanote.theme;

import java.util.Locale;
import java.util.prefs.Preferences;

public class LanguageManager {

    private static final Preferences prefs = Preferences.userRoot().node("com.example.takeanote");
    private static final String KEY_LANGUAGE = "selectedLanguage";

    public static final String LANG_ES = "es";
    public static final String LANG_EN = "en";
    public static final String LANG_DE = "de";

    public static void setLanguage(String language) {
        prefs.put(KEY_LANGUAGE, language);
    }

    public static String getLanguage() {
        return prefs.get(KEY_LANGUAGE, LANG_ES);
    }

    public static Locale getLocale() {
        return switch (getLanguage()) {
            case LANG_EN -> Locale.ENGLISH;
            case LANG_DE -> Locale.GERMAN;
            default -> new Locale("es", "ES");
        };
    }
}