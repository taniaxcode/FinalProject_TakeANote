package com.example.takeanote.controller.login;

import com.example.takeanote.Session;
import com.example.takeanote.TakeANoteApp;
import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.model.User;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.login.RegistroPendienteService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.Objects;
import java.util.ResourceBundle;

public class VerifyCodeController {

    @FXML private StackPane root;
    @FXML private ImageView backgroundImage;
    @FXML private Pane overlay;
    @FXML private VBox authCard;

    @FXML private Label infoLabel;
    @FXML private TextField verificationCodeField;
    @FXML private Button verifyButton;
    @FXML private Button resendCodeButton;
    @FXML private Label messageLabel;

    private static final int RESEND_COOLDOWN_SECONDS = 180; // 3 minutos. Usa 120 para 2 minutos.

    private Timeline resendTimeline;
    private int resendSecondsLeft;
    private String resendDefaultText;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final RegistroPendienteService registroPendienteService = new RegistroPendienteService();

    private ResourceBundle bundle;

    private String correoPendiente;
    private String nombrePendiente;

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

        if (resendCodeButton != null) {
            resendDefaultText = resendCodeButton.getText();
        }
    }

    public void setDatosRegistroPendiente(String correo, String nombre) {
        this.correoPendiente = correo;
        this.nombrePendiente = nombre;

        if (infoLabel != null) {
            infoLabel.setText(
                    MessageFormat.format(
                            bundle.getString("verify.info.withEmail"),
                            correo
                    )
            );
        }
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

    @FXML
    private void onVerifyCode(ActionEvent event) {
        String codigo = verificationCodeField.getText() != null
                ? verificationCodeField.getText().trim()
                : "";

        if (correoPendiente == null || correoPendiente.isBlank()) {
            messageLabel.setText(bundle.getString("verify.error.noPending"));
            return;
        }

        if (codigo.isBlank()) {
            messageLabel.setText(bundle.getString("verify.error.emptyCode"));
            return;
        }

        if (!codigo.matches("\\d{6}")) {
            messageLabel.setText(bundle.getString("verify.error.invalidCodeFormat"));
            return;
        }

        try {
            boolean verificado = registroPendienteService.confirmarRegistro(correoPendiente, codigo);

            if (!verificado) {
                messageLabel.setText(bundle.getString("verify.error.verifyFailed"));
                return;
            }

            Integer idUsuario = usuarioDAO.obtenerIdPorCorreo(correoPendiente).orElse(null);

            if (idUsuario == null) {
                messageLabel.setText(bundle.getString("verify.error.noUserCreated"));
                return;
            }

            detenerTemporizadorReenvio();

            String nombreSeguro = nombrePendiente;

            if (nombreSeguro == null || nombreSeguro.isBlank()) {
                nombreSeguro = correoPendiente;
            }

            SessionManager.iniciarSesion(idUsuario, correoPendiente, nombreSeguro);

            User usuario = new User(
                    idUsuario.longValue(),
                    nombreSeguro,
                    correoPendiente
            );

            Session.setUser(usuario);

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
            messageLabel.setText(
                    MessageFormat.format(
                            bundle.getString("verify.error.verifyGeneric"),
                            e.getMessage()
                    )
            );
        }
    }

    @FXML
    private void onResendCode(ActionEvent event) {
        if (resendCodeButton != null && resendCodeButton.isDisabled()) {
            return;
        }

        if (correoPendiente == null || correoPendiente.isBlank()) {
            messageLabel.setText(bundle.getString("verify.error.noPendingResend"));
            return;
        }

        try {
            boolean reenviado = registroPendienteService.reenviarCodigo(correoPendiente);

            if (!reenviado) {
                messageLabel.setText(bundle.getString("verify.error.resendFailed"));
                return;
            }

            messageLabel.setText(bundle.getString("verify.success.resent"));
            bloquearReenvioCodigo();

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(
                    MessageFormat.format(
                            bundle.getString("verify.error.resendGeneric"),
                            e.getMessage()
                    )
            );
        }
    }

    private void bloquearReenvioCodigo() {
        if (resendCodeButton == null) {
            return;
        }

        detenerTemporizadorReenvio();

        resendSecondsLeft = RESEND_COOLDOWN_SECONDS;

        resendCodeButton.setDisable(true);
        actualizarTextoBotonReenvio();

        resendTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), event -> {
                    resendSecondsLeft--;

                    if (resendSecondsLeft <= 0) {
                        desbloquearReenvioCodigo();
                    } else {
                        actualizarTextoBotonReenvio();
                    }
                })
        );

        resendTimeline.setCycleCount(Timeline.INDEFINITE);
        resendTimeline.play();
    }

    private void desbloquearReenvioCodigo() {
        detenerTemporizadorReenvio();

        if (resendCodeButton != null) {
            resendCodeButton.setDisable(false);
            resendCodeButton.setText(obtenerTextoReenvioOriginal());
        }
    }

    private void actualizarTextoBotonReenvio() {
        if (resendCodeButton == null) {
            return;
        }

        int minutos = resendSecondsLeft / 60;
        int segundos = resendSecondsLeft % 60;

        resendCodeButton.setText(
                String.format(
                        "%s (%02d:%02d)",
                        obtenerTextoReenvioOriginal(),
                        minutos,
                        segundos
                )
        );
    }

    private String obtenerTextoReenvioOriginal() {
        if (resendDefaultText != null && !resendDefaultText.isBlank()) {
            return resendDefaultText;
        }

        return bundle.getString("verify.resend");
    }

    private void detenerTemporizadorReenvio() {
        if (resendTimeline != null) {
            resendTimeline.stop();
            resendTimeline = null;
        }
    }

    @FXML
    private void goLogin(ActionEvent event) {
        try {
            detenerTemporizadorReenvio();

            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(getClass().getResource("/com/example/takeanote/views/auth/login.fxml")),
                    bundle
            );

            StackPane loginView = loader.load();
            root.getScene().setRoot(loginView);

        } catch (IOException e) {
            e.printStackTrace();
            messageLabel.setText(bundle.getString("verify.error.backLogin"));
        }
    }
}