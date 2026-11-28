package com.example.takeanote.controller.login;

import com.example.takeanote.TakeANoteApp;
import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.login.CodigoSeguridadService;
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
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.text.MessageFormat;
import java.util.Objects;
import java.util.ResourceBundle;
import javafx.scene.control.ProgressBar;

public class ForgotPasswordController {

    @FXML private StackPane root;

    @FXML private TextField emailField;
    @FXML private TextField codeField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label messageLabel;
    @FXML private ImageView backgroundImage;
    @FXML private VBox resetBox;
    @FXML private Button sendCodeButton;
    @FXML private ProgressBar passwordStrengthBar;
    @FXML private Label passwordStrengthLabel;

    private final CodigoSeguridadService codigoSeguridadService = new CodigoSeguridadService();
    private ResourceBundle bundle;
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();


    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        backgroundImage.fitWidthProperty().bind(root.widthProperty());
        backgroundImage.fitHeightProperty().bind(root.heightProperty());

        setBackground();
        clearMessage();
        prepararMedidorPassword();
        ocultarResetBox();
    }

    private void actualizarMedidorPassword(String password) {
        if (password == null || password.isBlank()) {
            passwordStrengthBar.setProgress(0);
            passwordStrengthLabel.setText(bundle.getString("register.strength.default"));
            actualizarClaseBarraPassword("");
            return;
        }

        int score = calcularDificultadPassword(password);

        if (score <= 1) {
            passwordStrengthBar.setProgress(0.20);
            passwordStrengthLabel.setText(bundle.getString("register.strength.veryWeak"));
            actualizarClaseBarraPassword("strength-weak");

        } else if (score == 2) {
            passwordStrengthBar.setProgress(0.40);
            passwordStrengthLabel.setText(bundle.getString("register.strength.weak"));
            actualizarClaseBarraPassword("strength-weak");

        } else if (score == 3) {
            passwordStrengthBar.setProgress(0.60);
            passwordStrengthLabel.setText(bundle.getString("register.strength.medium"));
            actualizarClaseBarraPassword("strength-medium");

        } else if (score == 4) {
            passwordStrengthBar.setProgress(0.80);
            passwordStrengthLabel.setText(bundle.getString("register.strength.strong"));
            actualizarClaseBarraPassword("strength-strong");

        } else {
            passwordStrengthBar.setProgress(1.00);
            passwordStrengthLabel.setText(bundle.getString("register.strength.veryStrong"));
            actualizarClaseBarraPassword("strength-very-strong");
        }
    }

    private int calcularDificultadPassword(String password) {
        int score = 0;

        if (password.length() >= 8) {
            score++;
        }

        if (password.length() >= 12) {
            score++;
        }

        if (password.matches(".*[a-z].*")) {
            score++;
        }

        if (password.matches(".*[A-Z].*")) {
            score++;
        }

        if (password.matches(".*\\d.*")) {
            score++;
        }

        if (password.matches(".*[^a-zA-Z0-9].*")) {
            score++;
        }

        return Math.min(score, 5);
    }

    private void actualizarClaseBarraPassword(String strengthClass) {
        passwordStrengthBar.getStyleClass().removeAll(
                "strength-weak",
                "strength-medium",
                "strength-strong",
                "strength-very-strong"
        );

        if (strengthClass != null && !strengthClass.isBlank()) {
            passwordStrengthBar.getStyleClass().add(strengthClass);
        }
    }

    private void setBackground() {
        try {
            String backgroundPath = ThemeManager.getAuthBackground();
            if (backgroundPath == null || backgroundPath.isBlank()) {
                return;
            }

            URL imageUrl = getClass().getResource(backgroundPath);
            if (imageUrl != null) {
                backgroundImage.setImage(new Image(imageUrl.toExternalForm()));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clearMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }

    private void showMessage(String text) {
        messageLabel.setText(text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private void ocultarResetBox() {
        if (resetBox != null) {
            resetBox.setVisible(false);
            resetBox.setManaged(false);
        }
    }

    private void mostrarResetBox() {
        if (resetBox != null) {
            resetBox.setVisible(true);
            resetBox.setManaged(true);
        }
    }

    private void ocultarPasoCorreo() {
        if (emailField != null) {
            emailField.setVisible(false);
            emailField.setManaged(false);
        }

        if (sendCodeButton != null) {
            sendCodeButton.setVisible(false);
            sendCodeButton.setManaged(false);
        }
    }

    @FXML
    private void onSendCode(ActionEvent event) {
        String correo = emailField.getText() != null ? emailField.getText().trim().toLowerCase() : "";

        if (correo.isBlank()) {
            showMessage(bundle.getString("forgot.error.emptyEmail"));
            return;
        }

        if (!correo.contains("@") || !correo.contains(".")) {
            showMessage(bundle.getString("forgot.error.invalidEmail"));
            return;
        }

        try {
            boolean enviado = codigoSeguridadService.enviarCodigoRecuperacionPorCorreo(correo);

            if (!enviado) {
                showMessage(bundle.getString("forgot.error.sendCode"));
                return;
            }

            ocultarPasoCorreo();
            mostrarResetBox();
            showMessage(bundle.getString("forgot.success.codeSent"));

        } catch (Exception e) {
            e.printStackTrace();
            showMessage(
                    MessageFormat.format(
                            bundle.getString("forgot.error.sendGeneric"),
                            e.getMessage()
                    )
            );
        }
    }

    @FXML
    private void onResetPassword(ActionEvent event) {
        String correo = emailField.getText() != null ? emailField.getText().trim().toLowerCase() : "";
        String codigo = codeField.getText() != null ? codeField.getText().trim() : "";
        String nuevaPassword = newPasswordField.getText() != null ? newPasswordField.getText().trim() : "";
        String confirmPassword = confirmPasswordField.getText() != null ? confirmPasswordField.getText().trim() : "";

        if (correo.isBlank() || codigo.isBlank() || nuevaPassword.isBlank() || confirmPassword.isBlank()) {
            showMessage(bundle.getString("forgot.error.fillAllFields"));
            return;
        }

        if (!nuevaPassword.equals(confirmPassword)) {
            showMessage(bundle.getString("forgot.error.passwordMismatch"));
            return;
        }

        if (nuevaPassword.length() < 8) {
            showMessage(bundle.getString("forgot.error.shortPassword"));
            return;
        }

        try {
            if (codigoSeguridadService.esLaPasswordActual(correo, nuevaPassword)) {
                showMessage(bundle.getString("forgot.error.samePassword"));
                return;
            }

            boolean ok = codigoSeguridadService.restablecerPasswordPorCorreo(correo, codigo, nuevaPassword);

            if (!ok) {
                showMessage(bundle.getString("forgot.error.resetFailed"));
                return;
            }

            iniciarSesionDespuesDeCambiarPassword(correo);

        } catch (Exception e) {
            e.printStackTrace();
            showMessage(
                    MessageFormat.format(
                            bundle.getString("forgot.error.resetGeneric"),
                            e.getMessage()
                    )
            );
        }
    }

    private void prepararMedidorPassword() {
        if (newPasswordField == null || passwordStrengthBar == null || passwordStrengthLabel == null) {
            return;
        }

        passwordStrengthBar.setProgress(0);
        passwordStrengthLabel.setText(bundle.getString("register.strength.default"));

        newPasswordField.textProperty().addListener((observable, oldValue, newValue) -> {
            actualizarMedidorPassword(newValue);
        });
    }

    @FXML
    private void goLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(getClass().getResource("/com/example/takeanote/views/auth/login.fxml")),
                    bundle
            );

            Parent loginView = loader.load();
            root.getScene().setRoot(loginView);

        } catch (IOException e) {
            e.printStackTrace();
            showMessage(bundle.getString("forgot.error.backLogin"));
        }
    }

    private void iniciarSesionDespuesDeCambiarPassword(String correo) {
        try {
            Integer idUsuario = usuarioDAO.obtenerIdPorCorreo(correo).orElse(null);

            if (idUsuario == null) {
                showMessage(bundle.getString("forgot.error.userNotFound"));
                return;
            }

            String nombreUsuario = correo;

            SessionManager.iniciarSesion(idUsuario, correo, nombreUsuario);

            FXMLLoader loader = new FXMLLoader(
                    TakeANoteApp.class.getResource("/com/example/takeanote/views/layout.fxml"),
                    bundle
            );

            Parent layoutView = loader.load();

            Stage stage = (Stage) root.getScene().getWindow();
            Scene scene = new Scene(layoutView, 1100, 700);

            stage.setScene(scene);
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
            showMessage(
                    MessageFormat.format(
                            bundle.getString("forgot.error.resetGeneric"),
                            e.getMessage()
                    )
            );
        }
    }
}