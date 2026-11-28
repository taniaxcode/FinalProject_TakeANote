package com.example.takeanote.controller.login;

import com.example.takeanote.Session;
import com.example.takeanote.DemoMode;
import com.example.takeanote.TakeANoteApp;
import com.example.takeanote.model.User;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.AuthService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

public class LoginController {

    @FXML private StackPane root;
    @FXML private ImageView backgroundImage;
    @FXML private StackPane overlay;
    @FXML private VBox authCard;

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Button demoButton;
    @FXML private Label demoCredentialsLabel;
    @FXML private Hyperlink forgotPasswordLink;
    @FXML private Label noAccountLabel;
    @FXML private Button createAccountButton;

    private final AuthService authService = new AuthService();
    private ResourceBundle bundle;

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        backgroundImage.fitWidthProperty().bind(root.widthProperty());
        backgroundImage.fitHeightProperty().bind(root.heightProperty());

        setBackground(ThemeManager.getAuthBackground());
        applyAuthThemeClasses();
        boolean demoMode = DemoMode.isEnabled();
        setVisibleInDemo(demoButton, demoMode);
        setVisibleInDemo(demoCredentialsLabel, demoMode);
        setVisibleInDemo(forgotPasswordLink, !demoMode);
        setVisibleInDemo(rememberMeCheckBox, !demoMode);
        setVisibleInDemo(noAccountLabel, !demoMode);
        setVisibleInDemo(createAccountButton, !demoMode);
        hideError();
    }

    private void setVisibleInDemo(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void applyAuthThemeClasses() {
        overlay.getStyleClass().removeAll(
                "auth-overlay-night-study",
                "auth-overlay-sunset-desk",
                "auth-overlay-cozy-library"
        );
        overlay.getStyleClass().add(ThemeManager.getAuthOverlayClass());

        authCard.getStyleClass().removeAll(
                "auth-card-night-study",
                "auth-card-sunset-desk",
                "auth-card-cozy-library"
        );
        authCard.getStyleClass().add(ThemeManager.getAuthCardClass());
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

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    @FXML
    private void onLogin() {
        hideError();

        try {
            String email = emailField.getText() != null ? emailField.getText().trim() : "";
            String pass  = passwordField.getText() != null ? passwordField.getText().trim() : "";

            if (email.isEmpty() || pass.isEmpty()) {
                showError(bundle.getString("auth.error.emptyLogin"));
                return;
            }

            User user = authService.login(email, pass);

            if (user == null || user.getId() <= 0) {
                showError(bundle.getString("auth.error.invalidLogin"));
                return;
            }

            Session.setUser(user);

            int idUsuario = Math.toIntExact(user.getId());

            String correoUsuario = user.getEmail();
            String nombreUsuario = correoUsuario;

            SessionManager.iniciarSesion(
                    idUsuario,
                    correoUsuario,
                    nombreUsuario
            );

            System.out.println("Sesión iniciada correctamente");
            System.out.println("ID usuario: " + SessionManager.getUsuarioId());
            System.out.println("Correo: " + SessionManager.getCorreo());
            System.out.println("Nombre: " + SessionManager.getNombre());

            Preferences prefs = Preferences.userRoot().node("com.example.takeanote");

            if (rememberMeCheckBox.isSelected()) {
                prefs.putBoolean("loggedIn", true);
                prefs.put("rememberedEmail", user.getEmail());
            } else {
                prefs.putBoolean("loggedIn", false);
                prefs.remove("rememberedEmail");
            }

            FXMLLoader loader = new FXMLLoader(
                    TakeANoteApp.class.getResource("/com/example/takeanote/views/layout.fxml"),
                    bundle
            );

            Parent rootView = loader.load();
            System.out.println("ANTES DE CARGAR LAYOUT");
            System.out.println("SessionManager ID: " + SessionManager.getUsuarioId());
            System.out.println("SessionManager correo: " + SessionManager.getCorreo());
            System.out.println("SessionManager nombre: " + SessionManager.getNombre());
            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(rootView, 1100, 700));
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
            showError(bundle.getString("auth.error.invalidLogin"));
        }
    }

    @FXML
    private void onDemoLogin() {
        emailField.setText(DemoMode.EMAIL);
        passwordField.setText(DemoMode.PASSWORD);
        onLogin();
    }
    
    @FXML
    private void goRegister(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(getClass().getResource("/com/example/takeanote/views/auth/register.fxml")),
                    bundle
            );

            Parent registerView = loader.load();
            root.getScene().setRoot(registerView);

        } catch (IOException e) {
            e.printStackTrace();
            showError(bundle.getString("auth.error.openRegister"));
        }
    }

    @FXML
    private void goForgotPassword() {
        try {
            var resource = getClass().getResource("/com/example/takeanote/views/auth/forgot-password.fxml");

            if (resource == null) {
                throw new RuntimeException("No se encontró /com/example/takeanote/views/auth/forgot-password.fxml");
            }

            FXMLLoader loader = new FXMLLoader(resource, bundle);
            Parent rootView = loader.load();

            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(rootView));
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
            showError(bundle.getString("auth.error.openForgot"));
        }
    }
}