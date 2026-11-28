package com.example.takeanote.controller.login;

import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.security.PasswordUtils;
import com.example.takeanote.service.login.RegistroPendienteService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.Objects;
import java.util.ResourceBundle;

public class RegisterController {

    @FXML private StackPane root;
    @FXML private ImageView backgroundImage;
    @FXML private Pane overlay;
    @FXML private VBox authCard;

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button registerButton;

    @FXML private Label messageLabel;

    @FXML private ProgressBar passwordStrengthBar;
    @FXML private Label passwordStrengthLabel;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final RegistroPendienteService registroPendienteService = new RegistroPendienteService();
    private ResourceBundle bundle;

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        backgroundImage.fitWidthProperty().bind(root.widthProperty());
        backgroundImage.fitHeightProperty().bind(root.heightProperty());

        passwordField.textProperty().addListener((obs, oldValue, newValue) ->
                actualizarSeguridadPassword(newValue)
        );

        setBackground(ThemeManager.getAuthBackground());
        applyAuthThemeClasses();
        actualizarSeguridadPassword("");
    }

    private void applyAuthThemeClasses() {
        if (overlay != null) {
            overlay.getStyleClass().removeAll(
                    "auth-overlay-night-study",
                    "auth-overlay-sunset-desk",
                    "auth-overlay-cozy-library"
            );
            overlay.getStyleClass().add(ThemeManager.getAuthOverlayClass());
        }

        if (authCard != null) {
            authCard.getStyleClass().removeAll(
                    "auth-card-night-study",
                    "auth-card-sunset-desk",
                    "auth-card-cozy-library"
            );
            authCard.getStyleClass().add(ThemeManager.getAuthCardClass());
        }

        if (root != null) {
            root.getStyleClass().removeAll(
                    ThemeManager.THEME_NIGHT_STUDY,
                    ThemeManager.THEME_SUNSET_DESK,
                    ThemeManager.THEME_COZY_LIBRARY
            );
            root.getStyleClass().add(ThemeManager.getTheme());
        }
    }

    private void setBackground(String resourcePath) {
        try {
            Image image = new Image(
                    Objects.requireNonNull(getClass().getResource(resourcePath)).toExternalForm()
            );
            backgroundImage.setImage(image);
        } catch (Exception e) {
            System.err.println("No se pudo cargar el fondo: " + resourcePath);
            e.printStackTrace();
        }
    }

    @FXML
    private void onRegister(ActionEvent event) {
        String nombre = nameField.getText() != null ? nameField.getText().trim() : "";
        String correo = emailField.getText() != null ? emailField.getText().trim().toLowerCase() : "";
        String password = passwordField.getText() != null ? passwordField.getText().trim() : "";
        String confirmPassword = confirmPasswordField.getText() != null ? confirmPasswordField.getText().trim() : "";

        if (nombre.isBlank() || correo.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
            messageLabel.setText(bundle.getString("register.error.fillAllFields"));
            return;
        }

        if (!correo.contains("@") || !correo.contains(".")) {
            messageLabel.setText(bundle.getString("register.error.invalidEmail"));
            return;
        }

        if (password.length() < 4) {
            messageLabel.setText(bundle.getString("register.error.shortPassword"));
            return;
        }

        if (!password.equals(confirmPassword)) {
            messageLabel.setText(bundle.getString("register.error.passwordMismatch"));
            return;
        }

        try {
            if (usuarioDAO.existeCorreo(correo)) {
                messageLabel.setText(bundle.getString("register.error.emailExists"));
                return;
            }

            String hash = PasswordUtils.hashPassword(password);
            boolean solicitado = registroPendienteService.solicitarRegistro(nombre, correo, hash);

            if (!solicitado) {
                messageLabel.setText(bundle.getString("register.error.startRegister"));
                return;
            }

            abrirPantallaVerificacion(correo, nombre);

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(
                    MessageFormat.format(
                            bundle.getString("register.error.registerGeneric"),
                            e.getMessage()
                    )
            );
        }
    }

    private void abrirPantallaVerificacion(String correo, String nombre) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/example/takeanote/views/auth/verifyCode.fxml"),
                    bundle
            );

            Parent rootView = loader.load();

            VerifyCodeController controller = loader.getController();
            controller.setDatosRegistroPendiente(correo, nombre);

            Stage stage = (Stage) root.getScene().getWindow();
            Scene scene = new Scene(rootView);
            stage.setScene(scene);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText(bundle.getString("register.error.openVerify"));
        }
    }

    @FXML
    private void goLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(getClass().getResource("/com/example/takeanote/views/auth/login.fxml")),
                    bundle
            );

            StackPane loginView = loader.load();
            root.getScene().setRoot(loginView);

        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText(bundle.getString("register.error.backLogin"));
        }
    }

    private void actualizarSeguridadPassword(String password) {
        if (passwordStrengthBar == null || passwordStrengthLabel == null) {
            return;
        }

        if (password == null || password.isBlank()) {
            passwordStrengthBar.setProgress(0);
            passwordStrengthLabel.setText(bundle.getString("register.strength.default"));
            passwordStrengthBar.getStyleClass().removeAll(
                    "strength-weak", "strength-medium", "strength-strong", "strength-very-strong"
            );
            return;
        }

        int score = 0;

        if (password.length() >= 4) score++;
        if (password.length() >= 8) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[a-z].*")) score++;
        if (password.matches(".*\\d.*")) score++;
        if (password.matches(".*[^a-zA-Z0-9].*")) score++;

        double progress = Math.min(score / 6.0, 1.0);
        passwordStrengthBar.setProgress(progress);

        passwordStrengthBar.getStyleClass().removeAll(
                "strength-weak", "strength-medium", "strength-strong", "strength-very-strong"
        );

        if (score <= 2) {
            passwordStrengthLabel.setText(bundle.getString("register.strength.veryWeak"));
            passwordStrengthBar.getStyleClass().add("strength-weak");
        } else if (score <= 3) {
            passwordStrengthLabel.setText(bundle.getString("register.strength.weak"));
            passwordStrengthBar.getStyleClass().add("strength-weak");
        } else if (score <= 4) {
            passwordStrengthLabel.setText(bundle.getString("register.strength.medium"));
            passwordStrengthBar.getStyleClass().add("strength-medium");
        } else if (score == 5) {
            passwordStrengthLabel.setText(bundle.getString("register.strength.strong"));
            passwordStrengthBar.getStyleClass().add("strength-strong");
        } else {
            passwordStrengthLabel.setText(bundle.getString("register.strength.veryStrong"));
            passwordStrengthBar.getStyleClass().add("strength-very-strong");
        }
    }
}