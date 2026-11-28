package com.example.takeanote.controller.chat;

import com.example.takeanote.Session;
import com.example.takeanote.SharedFile;
import com.example.takeanote.controller.LayoutController;
import com.example.takeanote.dao.DocumentoDAO;
import com.example.takeanote.dao.chat.ChatDAO;
import com.example.takeanote.dao.chat.SalaActividadDAO;
import com.example.takeanote.model.User;
import com.example.takeanote.model.chat.JcefVideoCallWindow;
import com.example.takeanote.model.chat.Mensaje;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;

public class SalaChatController {

    @FXML private Label roomTitle;
    @FXML private Label roomTopicLabel;
    @FXML private Label onlineCountLabel;

    @FXML private ListView<String> messagesList;
    @FXML private TextField messageField;
    @FXML private WebView pomodoroWebView;
    @FXML private FlowPane fileContainer;
    @FXML private BorderPane mainContainer;

    private final DocumentoDAO documentoDAO = new DocumentoDAO();
    private final ChatDAO chatDAO = new ChatDAO();
    private final SalaActividadDAO actividadDAO = new SalaActividadDAO();

    private final String UPLOAD_DIR = System.getProperty("user.home") + "/TakeANote/uploads/";

    private String idSalaActual;
    private String nombreUsuario;

    private Timeline chatTimeline;

    private volatile boolean actualizandoSala = false;
    private volatile boolean cargandoArchivos = false;
    private volatile boolean enviandoMensaje = false;
    private volatile boolean cerrandoSala = false;

    private ResourceBundle bundle;

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        ThemeManager.applyTheme(mainContainer);

        User user = Session.getUser();
        this.nombreUsuario = obtenerNombreUsuario(user);

        configurarPomodoro();
        configurarCierreVentana();

        chatTimeline = new Timeline(new KeyFrame(Duration.seconds(3), event -> actualizarSalaEnSegundoPlano()));
        chatTimeline.setCycleCount(Animation.INDEFINITE);
        chatTimeline.play();

        new File(UPLOAD_DIR).mkdirs();
    }

    public void setRoomData(String idSala, String title) {
        this.idSalaActual = idSala;

        if (roomTitle != null) {
            roomTitle.setText(title + " [" + idSala + "]");
        }

        if (roomTopicLabel != null) {
            roomTopicLabel.setText(tf("chat.topic.current", t("chat.topic.default")));
        }

        cargarDatosSalaEnSegundoPlano();
    }

    private void cargarDatosSalaEnSegundoPlano() {
        Thread hilo = new Thread(() -> {
            try {
                registrarActividadSalaSeguro();

                List<SharedFile> archivos = obtenerArchivosSalaSeguro();
                List<Mensaje> mensajes = obtenerMensajesSalaSeguro();

                marcarMensajesSalaComoVistosSeguro();

                int totalOnline = contarMiembrosOnlineSeguro();

                Platform.runLater(() -> {
                    pintarArchivos(archivos);
                    pintarMensajes(mensajes);
                    pintarOnline(totalOnline);
                });

            } catch (Exception e) {
                e.printStackTrace();

                Platform.runLater(() -> {
                    if (onlineCountLabel != null) {
                        onlineCountLabel.setText(t("chat.online.offline"));
                    }
                });
            }
        }, "takeanote-cargar-sala");

        hilo.setDaemon(true);
        hilo.start();
    }

    private String obtenerNombreUsuario(User user) {
        if (user == null) {
            return t("chat.user.default");
        }

        try {
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                return user.getEmail().split("@")[0];
            }
        } catch (Exception ignored) {
        }

        return t("chat.user.default");
    }

    private int obtenerIdUsuarioActual() {
        if (Session.getUser() == null) {
            return -1;
        }

        try {
            return Math.toIntExact(Session.getUser().getId());
        } catch (Exception e) {
            return -1;
        }
    }

    private void configurarCierreVentana() {
        Platform.runLater(() -> {
            if (mainContainer == null || mainContainer.getScene() == null) {
                return;
            }

            Stage stage = (Stage) mainContainer.getScene().getWindow();

            if (stage != null) {
                stage.setOnCloseRequest(event -> {
                    detenerTimers();
                    salirDeSalaEnSegundoPlano();
                });
            }
        });
    }

    private void configurarPomodoro() {
        if (pomodoroWebView == null) {
            return;
        }

        WebEngine engine = pomodoroWebView.getEngine();
        engine.load("https://flocus.io/minimalist-pomodoro-timer/");
        pomodoroWebView.setZoom(0.8);
    }

    private void registrarActividadSalaSeguro() {
        int usuarioId = obtenerIdUsuarioActual();

        if (idSalaActual == null || idSalaActual.isBlank() || usuarioId == -1) {
            return;
        }

        try {
            actividadDAO.registrarActividad(idSalaActual, usuarioId);
        } catch (Exception e) {
            System.err.println("No se pudo registrar actividad de sala: " + e.getMessage());
        }
    }

    private int contarMiembrosOnlineSeguro() {
        if (idSalaActual == null || idSalaActual.isBlank()) {
            return 0;
        }

        try {
            return actividadDAO.contarMiembrosOnline(idSalaActual);
        } catch (Exception e) {
            System.err.println("No se pudo contar miembros online: " + e.getMessage());
            return -1;
        }
    }

    private List<Mensaje> obtenerMensajesSalaSeguro() {
        if (idSalaActual == null || idSalaActual.isBlank()) {
            return List.of();
        }

        try {
            return chatDAO.obtenerMensajesPorSala(idSalaActual);
        } catch (Exception e) {
            System.err.println("No se pudieron obtener mensajes: " + e.getMessage());
            return List.of();
        }
    }

    private List<SharedFile> obtenerArchivosSalaSeguro() {
        if (idSalaActual == null || idSalaActual.isBlank()) {
            return List.of();
        }

        try {
            return documentoDAO.getArchivosPorSala(idSalaActual);
        } catch (Exception e) {
            System.err.println("No se pudieron obtener archivos de sala: " + e.getMessage());
            return List.of();
        }
    }

    private void pintarOnline(int totalOnline) {
        if (onlineCountLabel == null) {
            return;
        }

        if (totalOnline < 0) {
            onlineCountLabel.setText(t("chat.online.offline"));
            return;
        }

        onlineCountLabel.setText(totalOnline == 1
                ? t("chat.online.one")
                : tf("chat.online.many", totalOnline));
    }

    private void marcarMensajesSalaComoVistosSeguro() {
        int usuarioId = obtenerIdUsuarioActual();

        if (idSalaActual == null || idSalaActual.isBlank() || usuarioId == -1) {
            return;
        }

        try {
            chatDAO.marcarMensajesSalaComoVistos(idSalaActual, usuarioId);
        } catch (Exception e) {
            System.err.println("No se pudieron marcar mensajes como vistos: " + e.getMessage());
        }
    }

    private void pintarMensajes(List<Mensaje> mensajes) {
        if (messagesList == null) {
            return;
        }

        messagesList.getItems().clear();

        if (mensajes == null || mensajes.isEmpty()) {
            return;
        }

        for (Mensaje mensaje : mensajes) {
            String remitente = mensaje.getRemitente() == null
                    ? t("chat.user.default")
                    : mensaje.getRemitente();

            String prefijo = remitente.equals(nombreUsuario)
                    ? t("chat.message.me") + ": "
                    : remitente + ": ";

            messagesList.getItems().add(prefijo + mensaje.getContenido());
        }

        messagesList.scrollTo(messagesList.getItems().size() - 1);
    }

    private void pintarArchivos(List<SharedFile> archivos) {
        if (fileContainer == null) {
            return;
        }

        fileContainer.getChildren().clear();

        if (archivos == null || archivos.isEmpty()) {
            return;
        }

        for (SharedFile archivo : archivos) {
            addFileToUI(archivo);
        }
    }

    private void salirDeSalaEnSegundoPlano() {
        if (cerrandoSala) {
            return;
        }

        cerrandoSala = true;

        Thread hilo = new Thread(() -> {
            try {
                int usuarioId = obtenerIdUsuarioActual();

                if (idSalaActual == null || idSalaActual.isBlank() || usuarioId == -1) {
                    return;
                }

                actividadDAO.eliminarActividad(idSalaActual, usuarioId);

            } catch (Exception e) {
                System.err.println("No se pudo salir de la sala: " + e.getMessage());
            } finally {
                cerrandoSala = false;
            }
        }, "takeanote-salir-sala");

        hilo.setDaemon(true);
        hilo.start();
    }

    private void detenerTimers() {
        if (chatTimeline != null) {
            chatTimeline.stop();
        }
    }

    @FXML
    private void onUploadFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(t("chat.files.chooserTitle"));

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        t("chat.files.chooserFilter"),
                        "*.pdf", "*.png", "*.jpg", "*.jpeg", "*.docx", "*.txt", "*.zip"
                )
        );

        File selected = fileChooser.showOpenDialog(mainContainer.getScene().getWindow());

        int usuarioId = obtenerIdUsuarioActual();

        if (selected == null || idSalaActual == null || idSalaActual.isBlank() || usuarioId == -1) {
            return;
        }

        Thread hilo = new Thread(() -> {
            try {
                byte[] archivoBytes = Files.readAllBytes(selected.toPath());
                String nombre = selected.getName();
                String extension = getExtension(selected);

                int idGenerado = documentoDAO.guardarArchivo(
                        nombre,
                        extension,
                        archivoBytes,
                        idSalaActual,
                        usuarioId
                );

                if (idGenerado != -1) {
                    File destino = new File(UPLOAD_DIR + nombre);
                    Files.copy(selected.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING);

                    SharedFile nuevoArchivo = new SharedFile(
                            idGenerado,
                            nombre,
                            extension,
                            destino.getAbsolutePath()
                    );

                    registrarActividadSalaSeguro();

                    Platform.runLater(() -> {
                        addFileToUI(nuevoArchivo);
                        showCustomAlert(t("common.success"), t("chat.files.uploadSuccess"));
                    });

                    actualizarSalaEnSegundoPlano();
                }

            } catch (IOException e) {
                e.printStackTrace();

                Platform.runLater(() ->
                        showCustomAlert(t("common.error"), t("chat.files.uploadFailed"))
                );
            }
        }, "takeanote-subir-archivo");

        hilo.setDaemon(true);
        hilo.start();
    }

    private void addFileToUI(SharedFile sharedFile) {
        VBox chip = new VBox(5);
        chip.getStyleClass().add("file-chip");
        chip.setAlignment(javafx.geometry.Pos.CENTER);

        Label icon = new Label("📄");
        String extension = sharedFile.getTipo() == null ? "" : sharedFile.getTipo().toLowerCase();

        if (extension.equals("pdf")) {
            icon.setText("📕");
        } else if (extension.equals("png") || extension.equals("jpg") || extension.equals("jpeg")) {
            icon.setText("🖼");
        }

        icon.getStyleClass().add("file-icon");

        Label name = new Label(sharedFile.getNombre());
        name.getStyleClass().add("file-name-label");

        Button btnBorrar = new Button("×");
        btnBorrar.getStyleClass().add("btn-delete-file");
        btnBorrar.setTranslateX(35);

        btnBorrar.setOnAction(event -> {
            event.consume();
            confirmarEliminacion(sharedFile, chip);
        });

        chip.getChildren().addAll(btnBorrar, icon, name);

        chip.setOnMouseClicked(event -> {
            File localFile = new File(UPLOAD_DIR + sharedFile.getNombre());

            if (localFile.exists()) {
                abrirArchivo(localFile);
            } else {
                Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
                confirmacion.setTitle(t("chat.files.notFoundTitle"));
                confirmacion.setHeaderText(t("chat.files.notFoundHeader"));
                confirmacion.setContentText(tf("chat.files.downloadQuestion", sharedFile.getNombre()));
                confirmacion.setGraphic(null);

                ButtonType cancelarBtn = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
                ButtonType descargarBtn = new ButtonType(t("chat.files.download"), ButtonBar.ButtonData.OK_DONE);

                confirmacion.getButtonTypes().setAll(cancelarBtn, descargarBtn);

                aplicarEstiloDialog(confirmacion);

                confirmacion.showAndWait().ifPresent(response -> {
                    if (response == descargarBtn) {
                        descargarYAbrirEnSegundoPlano(sharedFile);
                    }
                });
            }
        });

        fileContainer.getChildren().add(chip);
    }

    private void descargarYAbrirEnSegundoPlano(SharedFile sharedFile) {
        Thread hilo = new Thread(() -> {
            byte[] contenido = documentoDAO.obtenerContenidoArchivo(sharedFile.getId());

            if (contenido == null || contenido.length == 0) {
                Platform.runLater(() ->
                        showCustomAlert(t("common.error"), t("chat.files.contentNotFound"))
                );
                return;
            }

            try {
                File destino = new File(UPLOAD_DIR + sharedFile.getNombre());
                Files.write(destino.toPath(), contenido);

                Platform.runLater(() -> {
                    showCustomAlert(t("common.success"), tf("chat.files.downloadSuccess", UPLOAD_DIR));
                    abrirArchivo(destino);
                });

            } catch (IOException e) {
                e.printStackTrace();

                Platform.runLater(() ->
                        showCustomAlert(t("common.error"), t("chat.files.writeFailed"))
                );
            }
        }, "takeanote-descargar-archivo");

        hilo.setDaemon(true);
        hilo.start();
    }

    private void abrirArchivo(File file) {
        if (!Desktop.isDesktopSupported()) {
            return;
        }

        try {
            Desktop.getDesktop().open(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String getExtension(File file) {
        String name = file.getName();
        int lastIndex = name.lastIndexOf(".");
        return lastIndex == -1 ? "" : name.substring(lastIndex + 1);
    }

    @FXML
    public void onSend() {
        if (enviandoMensaje) {
            return;
        }

        String texto = messageField.getText() == null ? "" : messageField.getText().trim();

        if (texto.isEmpty() || idSalaActual == null || idSalaActual.isBlank()) {
            return;
        }

        messageField.clear();
        enviandoMensaje = true;

        Thread hilo = new Thread(() -> {
            try {
                boolean enviado = chatDAO.enviarMensaje(new Mensaje(nombreUsuario, texto), idSalaActual);

                if (!enviado) {
                    Platform.runLater(() ->
                            showCustomAlert(t("common.error"), t("chat.message.sendFailed"))
                    );
                    return;
                }

                registrarActividadSalaSeguro();

                int usuarioId = obtenerIdUsuarioActual();

                if (usuarioId != -1) {
                    chatDAO.marcarMensajesSalaComoVistos(idSalaActual, usuarioId);
                }

                List<Mensaje> mensajes = obtenerMensajesSalaSeguro();
                int totalOnline = contarMiembrosOnlineSeguro();

                Platform.runLater(() -> {
                    pintarMensajes(mensajes);
                    pintarOnline(totalOnline);
                });

            } catch (Exception e) {
                e.printStackTrace();

                Platform.runLater(() ->
                        showCustomAlert(t("common.error"), t("chat.message.sendFailed"))
                );

            } finally {
                enviandoMensaje = false;
            }
        }, "takeanote-enviar-mensaje");

        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    public void onBack(ActionEvent event) {
        detenerTimers();
        salirDeSalaEnSegundoPlano();

        try {
            ResourceBundle bundle = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );

            FXMLLoader layoutLoader = new FXMLLoader(
                    getClass().getResource("/com/example/takeanote/views/layout.fxml"),
                    bundle
            );

            Parent root = layoutLoader.load();
            LayoutController layoutController = layoutLoader.getController();

            FXMLLoader roomsLoader = new FXMLLoader(
                    getClass().getResource("/com/example/takeanote/views/chat/salasEstudio.fxml"),
                    bundle
            );

            Node roomsView = roomsLoader.load();
            layoutController.getContentArea().getChildren().setAll(roomsView);

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            Scene scene = new Scene(root, 1100, 700);

            String appCss = getClass()
                    .getResource("/com/example/takeanote/views/css/app.css")
                    .toExternalForm();

            scene.getStylesheets().add(appCss);

            stage.setScene(scene);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            showCustomAlert(t("common.error"), t("chat.error.backToRooms"));
        }
    }

    private void confirmarEliminacion(SharedFile sharedFile, VBox chipNode) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(t("chat.files.deleteTitle"));
        alert.setHeaderText(t("chat.files.deleteHeader"));
        alert.setContentText(t("chat.files.deleteContent"));
        alert.setGraphic(null);

        ButtonType cancelarBtn = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType eliminarBtn = new ButtonType(t("common.delete"), ButtonBar.ButtonData.OK_DONE);

        alert.getButtonTypes().setAll(cancelarBtn, eliminarBtn);

        aplicarEstiloDialog(alert);

        DialogPane pane = alert.getDialogPane();

        Button eliminarButton = (Button) pane.lookupButton(eliminarBtn);
        Button cancelarButton = (Button) pane.lookupButton(cancelarBtn);

        if (eliminarButton != null) {
            eliminarButton.getStyleClass().add("rooms-dialog-danger-button");
        }

        if (cancelarButton != null) {
            cancelarButton.getStyleClass().add("rooms-dialog-secondary-button");
        }

        alert.showAndWait().ifPresent(response -> {
            if (response != eliminarBtn) {
                return;
            }

            int currentUserId = obtenerIdUsuarioActual();

            if (currentUserId == -1) {
                showCustomAlert(t("common.error"), t("chat.error.invalidSession"));
                return;
            }

            Thread hilo = new Thread(() -> {
                try {
                    boolean eliminado = documentoDAO.eliminarArchivo(sharedFile.getId(), currentUserId);

                    if (eliminado) {
                        registrarActividadSalaSeguro();

                        Platform.runLater(() -> {
                            fileContainer.getChildren().remove(chipNode);
                            showCustomAlert(t("chat.files.deletedTitle"), t("chat.files.deletedMessage"));
                        });

                        actualizarSalaEnSegundoPlano();

                    } else {
                        Platform.runLater(() ->
                                showCustomAlert(t("common.error"), t("chat.files.deleteNotAllowed"))
                        );
                    }

                } catch (Exception e) {
                    e.printStackTrace();

                    Platform.runLater(() ->
                            showCustomAlert(t("common.error"), t("chat.files.deleteFailed"))
                    );
                }
            }, "takeanote-eliminar-archivo");

            hilo.setDaemon(true);
            hilo.start();
        });
    }

    @FXML
    private void onVideoCall() {
        String roomUrl = "https://meet.jit.si/" + buildJitsiRoomName();
        JcefVideoCallWindow.open(roomUrl);
    }

    private String buildJitsiRoomName() {
        String titulo = roomTitle != null ? roomTitle.getText() : "sala";
        String limpio = normalizeRoomName(titulo);

        if (idSalaActual != null && !idSalaActual.isBlank()) {
            limpio = limpio + "-" + normalizeRoomName(idSalaActual);
        }

        return "takeanote-" + limpio;
    }

    private String normalizeRoomName(String value) {
        if (value == null || value.isBlank()) {
            return "sala";
        }

        String normalized = value
                .toLowerCase()
                .replaceAll("\\[.*?\\]", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+", "")
                .replaceAll("-+$", "");

        return normalized.isBlank() ? "sala" : normalized;
    }

    private void actualizarSalaEnSegundoPlano() {
        if (actualizandoSala) {
            return;
        }

        if (idSalaActual == null || idSalaActual.isBlank()) {
            return;
        }

        actualizandoSala = true;

        Thread hilo = new Thread(() -> {
            try {
                registrarActividadSalaSeguro();

                List<Mensaje> mensajes = obtenerMensajesSalaSeguro();

                marcarMensajesSalaComoVistosSeguro();

                int totalOnline = contarMiembrosOnlineSeguro();

                Platform.runLater(() -> {
                    pintarMensajes(mensajes);
                    pintarOnline(totalOnline);
                });

            } catch (Exception e) {
                e.printStackTrace();

                Platform.runLater(() -> {
                    if (onlineCountLabel != null) {
                        onlineCountLabel.setText(t("chat.online.offline"));
                    }
                });

            } finally {
                actualizandoSala = false;
            }
        }, "takeanote-actualizar-sala");

        hilo.setDaemon(true);
        hilo.start();
    }

    private void showCustomAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType(t("common.accept"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);

        DialogPane pane = alert.getDialogPane();
        Button aceptarButton = (Button) pane.lookupButton(aceptarBtn);

        if (aceptarButton != null) {
            aceptarButton.getStyleClass().add("rooms-dialog-primary-button");
        }

        alert.showAndWait();
    }

    private void aplicarEstiloDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/chat.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception ignored) {
        }

        dialog.setGraphic(null);
        pane.setGraphic(null);

        if (!pane.getStyleClass().contains("rooms-dialog-pane")) {
            pane.getStyleClass().add("rooms-dialog-pane");
        }

        if (mainContainer != null && mainContainer.getScene() != null && mainContainer.getScene().getRoot() != null) {
            for (String styleClass : mainContainer.getScene().getRoot().getStyleClass()) {
                if (styleClass.startsWith("theme-") && !pane.getStyleClass().contains(styleClass)) {
                    pane.getStyleClass().add(styleClass);
                }
            }
        }

        for (ButtonType buttonType : pane.getButtonTypes()) {
            Node node = pane.lookupButton(buttonType);

            if (node instanceof Button button) {
                button.getStyleClass().removeAll(
                        "rooms-dialog-primary-button",
                        "rooms-dialog-secondary-button",
                        "rooms-dialog-danger-button"
                );

                if (buttonType.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    button.getStyleClass().add("rooms-dialog-secondary-button");
                } else if (buttonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                    button.getStyleClass().add("rooms-dialog-primary-button");
                } else {
                    button.getStyleClass().add("rooms-dialog-secondary-button");
                }
            }
        }
    }

    private String t(String key) {
        if (bundle == null) {
            bundle = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );
        }

        return bundle.containsKey(key) ? bundle.getString(key) : key;
    }

    private String tf(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }
}