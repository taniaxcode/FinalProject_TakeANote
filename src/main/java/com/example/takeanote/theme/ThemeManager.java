package com.example.takeanote.theme;

import javafx.scene.Parent;
import javafx.scene.Scene;

import java.util.List;
import java.util.prefs.Preferences;

public class ThemeManager {

    private static final Preferences prefs = Preferences.userRoot().node("com.example.takeanote");
    private static final String KEY_THEME = "selectedTheme";

    /*
     * =========================================================
     * TEMAS NUEVOS OFICIALES
     * =========================================================
     */

    public static final String THEME_CLASSIC_PASTEL = "theme-classic-pastel";
    public static final String THEME_NIGHT_STUDY = "theme-night-study";
    public static final String THEME_SOFT_ACADEMIC = "theme-soft-academic";

    /*
     * =========================================================
     * TEMAS ANTIGUOS
     * Se mantienen solo para compatibilidad.
     * No los uses ya en vistas nuevas.
     * =========================================================
     */

    @Deprecated
    public static final String THEME_SUNSET_DESK = "theme-sunset-desk";

    @Deprecated
    public static final String THEME_COZY_LIBRARY = "theme-cozy-library";

    /*
     * =========================================================
     * CLASES DE TEMA QUE SE DEBEN LIMPIAR DEL ROOT
     * =========================================================
     */

    private static final List<String> ALL_THEME_CLASSES = List.of(
            THEME_CLASSIC_PASTEL,
            THEME_NIGHT_STUDY,
            THEME_SOFT_ACADEMIC,

            // antiguas
            THEME_SUNSET_DESK,
            THEME_COZY_LIBRARY,
            "theme-night-bloom",
            "theme-dark",
            "theme-neutral",
            "theme-sunset",
            "theme-cozy",
            "theme-night",
            "theme-soft-pastel",
            "theme-blue-mist"
    );

    /*
     * =========================================================
     * GUARDAR / LEER TEMA
     * =========================================================
     */

    public static void setTheme(String theme) {
        prefs.put(KEY_THEME, normalizeTheme(theme));
    }

    public static String getTheme() {
        return normalizeTheme(prefs.get(KEY_THEME, THEME_CLASSIC_PASTEL));
    }

    public static boolean isValidTheme(String theme) {
        String normalized = normalizeTheme(theme);

        return THEME_CLASSIC_PASTEL.equals(normalized)
                || THEME_NIGHT_STUDY.equals(normalized)
                || THEME_SOFT_ACADEMIC.equals(normalized);
    }

    /*
     * =========================================================
     * APLICAR TEMA A JAVAFX
     * =========================================================
     */

    public static void applyTheme(Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }

        applyTheme(scene.getRoot());
    }

    public static void applyTheme(Parent root) {
        if (root == null) {
            return;
        }

        root.getStyleClass().removeAll(ALL_THEME_CLASSES);

        if (!root.getStyleClass().contains("app-root")) {
            root.getStyleClass().add("app-root");
        }

        String theme = getTheme();

        if (!root.getStyleClass().contains(theme)) {
            root.getStyleClass().add(theme);
        }
    }

    public static void applyTheme(Parent root, String theme) {
        if (root == null) {
            return;
        }

        String normalizedTheme = normalizeTheme(theme);
        setTheme(normalizedTheme);

        root.getStyleClass().removeAll(ALL_THEME_CLASSES);

        if (!root.getStyleClass().contains("app-root")) {
            root.getStyleClass().add("app-root");
        }

        root.getStyleClass().add(normalizedTheme);
    }

    /*
     * =========================================================
     * NOMBRES VISIBLES EN AJUSTES
     * =========================================================
     */

    public static String getDisplayName(String theme) {
        return switch (normalizeTheme(theme)) {
            case THEME_NIGHT_STUDY -> "Night Study";
            case THEME_SOFT_ACADEMIC -> "Soft Academic";
            case THEME_CLASSIC_PASTEL -> "Classic Pastel";
            default -> "Classic Pastel";
        };
    }

    public static String fromDisplayName(String displayName) {
        if (displayName == null) {
            return THEME_CLASSIC_PASTEL;
        }

        return switch (displayName.trim()) {
            case "Night Study" -> THEME_NIGHT_STUDY;
            case "Soft Academic" -> THEME_SOFT_ACADEMIC;
            case "Classic Pastel" -> THEME_CLASSIC_PASTEL;
            default -> THEME_CLASSIC_PASTEL;
        };
    }

    public static List<String> getDisplayNames() {
        return List.of(
                "Classic Pastel",
                "Night Study",
                "Soft Academic"
        );
    }

    /*
     * =========================================================
     * AUTH BACKGROUND
     * =========================================================
     * Puedes cambiar las imágenes luego.
     * De momento:
     * - Classic Pastel usa bg3.png
     * - Night Study usa bg1.png
     * - Soft Academic usa bg2.png
     */

    public static String getAuthBackground() {
        return switch (getTheme()) {
            case THEME_NIGHT_STUDY -> "/com/example/takeanote/backgrounds/bg1.png";
            case THEME_SOFT_ACADEMIC -> "/com/example/takeanote/backgrounds/bg2.png";
            case THEME_CLASSIC_PASTEL -> "/com/example/takeanote/backgrounds/bg3.png";
            default -> "/com/example/takeanote/backgrounds/bg3.png";
        };
    }

    /*
     * =========================================================
     * AUTH OVERLAY
     * =========================================================
     * Importante:
     * Mantengo tus clases actuales correctas:
     * - auth-overlay-night-study
     * - auth-overlay-sunset-desk
     * - auth-overlay-cozy-library
     *
     * Para no romper tu CSS actual de auth:
     * - Classic Pastel reutiliza sunset desk
     * - Night Study reutiliza night study
     * - Soft Academic reutiliza cozy library
     */

    public static String getAuthOverlayClass() {
        return switch (getTheme()) {
            case THEME_NIGHT_STUDY -> "auth-overlay-night-study";
            case THEME_SOFT_ACADEMIC -> "auth-overlay-cozy-library";
            case THEME_CLASSIC_PASTEL -> "auth-overlay-sunset-desk";
            default -> "auth-overlay-sunset-desk";
        };
    }

    public static String getAuthCardClass() {
        return switch (getTheme()) {
            case THEME_NIGHT_STUDY -> "auth-card-night-study";
            case THEME_SOFT_ACADEMIC -> "auth-card-cozy-library";
            case THEME_CLASSIC_PASTEL -> "auth-card-sunset-desk";
            default -> "auth-card-sunset-desk";
        };
    }

    /*
     * =========================================================
     * NORMALIZADOR
     * =========================================================
     * Esto evita que la app se rompa si había un tema viejo guardado.
     */

    private static String normalizeTheme(String theme) {
        if (theme == null || theme.isBlank()) {
            return THEME_CLASSIC_PASTEL;
        }

        return switch (theme) {
            case THEME_CLASSIC_PASTEL -> THEME_CLASSIC_PASTEL;
            case THEME_NIGHT_STUDY -> THEME_NIGHT_STUDY;
            case THEME_SOFT_ACADEMIC -> THEME_SOFT_ACADEMIC;

            // Compatibilidad con temas viejos
            case THEME_SUNSET_DESK -> THEME_CLASSIC_PASTEL;
            case THEME_COZY_LIBRARY -> THEME_SOFT_ACADEMIC;
            case "theme-night-bloom", "theme-dark", "theme-night" -> THEME_NIGHT_STUDY;
            case "theme-neutral", "theme-soft-pastel", "theme-blue-mist" -> THEME_CLASSIC_PASTEL;

            default -> THEME_CLASSIC_PASTEL;
        };
    }
}