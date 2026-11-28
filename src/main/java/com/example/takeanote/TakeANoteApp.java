package com.example.takeanote;

import com.example.takeanote.model.User;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.AuthService;
import com.example.takeanote.theme.LanguageManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

public class TakeANoteApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        comprobarConexionBaseDatos();

        Preferences prefs = Preferences.userRoot().node("com.example.takeanote");

        boolean loggedIn = prefs.getBoolean("loggedIn", false);
        String savedEmail = prefs.get("rememberedEmail", null);

        if (!DemoMode.isEnabled() && loggedIn && savedEmail != null && !savedEmail.isBlank()) {
            try {
                AuthService authService = new AuthService();
                User user = authService.findUserByEmail(savedEmail);

                if (user != null && user.getId() > 0) {
                    restaurarSesion(user);

                    cargarVista(stage, "/com/example/takeanote/views/layout.fxml");
                    return;
                }

                limpiarSesionRecordada(prefs);

            } catch (Exception e) {
                System.err.println("No se pudo restaurar la sesión guardada.");
                e.printStackTrace();

                limpiarSesionRecordada(prefs);
            }
        }

        cargarVista(stage, "/com/example/takeanote/views/auth/login.fxml");
    }

    private void comprobarConexionBaseDatos() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            System.out.println("Base de datos conectada al iniciar la app");
        } catch (Exception e) {
            System.err.println("Error al conectar con la base de datos");
            e.printStackTrace();
        }
    }

    private void restaurarSesion(User user) {
        Session.setUser(user);

        SessionManager.iniciarSesion(
                Math.toIntExact(user.getId()),
                user.getEmail(),
                user.getEmail()
        );

        System.out.println("Sesión restaurada al abrir la app");
        System.out.println("ID usuario: " + SessionManager.getUsuarioId());
        System.out.println("Correo: " + SessionManager.getCorreo());
        System.out.println("Nombre: " + SessionManager.getNombre());
    }

    private void limpiarSesionRecordada(Preferences prefs) {
        Session.setUser(null);
        SessionManager.cerrarSesion();

        prefs.putBoolean("loggedIn", false);
        prefs.remove("rememberedEmail");
    }

    private void cargarVista(Stage stage, String fxmlPath) throws IOException {
        ResourceBundle bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        FXMLLoader fxmlLoader = new FXMLLoader(
                TakeANoteApp.class.getResource(fxmlPath),
                bundle
        );

        Scene scene = new Scene(fxmlLoader.load());

        stage.setTitle("Take a Note");
        stage.setScene(scene);

        stage.setWidth(1280);
        stage.setHeight(800);

        stage.setMinWidth(1280);
        stage.setMinHeight(800);

        stage.setResizable(true);
        stage.setMaximized(true);

        stage.maximizedProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue) {
                stage.setWidth(1280);
                stage.setHeight(800);
                stage.centerOnScreen();
            }
        });

        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}