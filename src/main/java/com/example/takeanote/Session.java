package com.example.takeanote;

import com.example.takeanote.model.User;
import com.example.takeanote.model.login.SessionManager;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Scanner;

public final class Session {

    private static User currentUser;

    private Session() {
    }

    public static void setUser(User user) {
        currentUser = user;

        if (user == null) {
            SessionManager.cerrarSesion();
            return;
        }

        SessionManager.iniciarSesion(
                Math.toIntExact(user.getId()),
                user.getEmail(),
                user.getNombre()
        );
    }

    public static User getUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void clear() {
        currentUser = null;
        SessionManager.cerrarSesion();
    }

    private static final String SESSION_FILE =
            System.getProperty("user.home") + "/.takeanote_session";

    public static void saveSession(User user) {
        if (user == null) {
            return;
        }

        try (PrintWriter writer = new PrintWriter(new File(SESSION_FILE))) {
            writer.println(user.getEmail());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String loadSession() {
        File file = new File(SESSION_FILE);

        if (file.exists()) {
            try (Scanner scanner = new Scanner(file)) {
                if (scanner.hasNextLine()) {
                    return scanner.nextLine();
                }
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
        }

        return null;
    }

    public static void clearSession() {
        File file = new File(SESSION_FILE);

        if (file.exists()) {
            file.delete();
        }
    }
}