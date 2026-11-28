package com.example.takeanote.controller.chat;

import com.example.takeanote.Session;
import com.example.takeanote.controller.CustomAlertController;
import com.example.takeanote.dao.chat.SalasEstudioDAO;
import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.model.User;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.text.MessageFormat;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

public class SalasEstudioController {

    @FXML private VBox roomsContainer;
    @FXML private TextField searchField;
    @FXML private ChoiceBox<String> filterChoice;
    @FXML private BorderPane mainContainer;

    private final SalasEstudioDAO salasDAO = new SalasEstudioDAO();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    private FilteredList<SalasEstudioDAO.SalaEstudio> filteredSalas;

    private ResourceBundle bundle;
    private Locale appLocale;

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        appLocale = LanguageManager.getLocale();

        if (mainContainer != null) {
            ThemeManager.applyTheme(mainContainer);
        }

        if (obtenerIdUsuarioActual() == -1) {
            showCustomAlert(
                    t("rooms.error.invalidSessionTitle"),
                    t("rooms.error.invalidSessionMessage")
            );
            return;
        }

        configurarFiltro();
        reload();

        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }

        if (filterChoice != null) {
            filterChoice.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> reload());
        }
    }



    private void configurarFiltro() {
        if (filterChoice == null) {
            return;
        }

        filterChoice.setItems(FXCollections.observableArrayList(
                t("rooms.filter.mine"),
                t("rooms.filter.all")
        ));

        filterChoice.setValue(t("rooms.filter.mine"));
        filterChoice.setDisable(false);
    }


    private void reload() {
        int idUsuario = obtenerIdUsuarioActual();

        if (idUsuario == -1) {
            showCustomAlert(
                    t("rooms.error.invalidSessionTitle"),
                    t("rooms.error.currentUser")
            );
            return;
        }

        boolean mostrarTodas = filterChoice != null
                && t("rooms.filter.all").equals(filterChoice.getValue());

        List<SalasEstudioDAO.SalaEstudio> salas = mostrarTodas
                ? salasDAO.obtenerTodasLasSalas()
                : salasDAO.obtenerSalasDeUsuario(idUsuario);

        filteredSalas = new FilteredList<>(
                FXCollections.observableArrayList(salas),
                sala -> true
        );

        applyFilters();
    }


    private void applyFilters() {
        if (filteredSalas == null || roomsContainer == null) {
            return;
        }

        String query = normalizar(searchField == null ? "" : searchField.getText());

        filteredSalas.setPredicate(sala -> {
            if (sala == null) {
                return false;
            }

            if (query.isEmpty()) {
                return true;
            }

            String titulo = normalizar(sala.getTitulo());
            String codigo = normalizar(sala.getId());
            String estado = normalizar(sala.getEstado());

            return titulo.contains(query)
                    || codigo.contains(query)
                    || estado.contains(query);
        });

        roomsContainer.getChildren().clear();

        if (filteredSalas.isEmpty()) {
            roomsContainer.getChildren().add(crearEstadoVacio());
            return;
        }

        for (SalasEstudioDAO.SalaEstudio sala : filteredSalas) {
            roomsContainer.getChildren().add(crearTarjetaSala(sala));
        }
    }
    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }

        String limpio = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return limpio.toLowerCase(appLocale).trim();
    }
    private VBox crearEstadoVacio() {
        Label title = new Label(t("rooms.empty.title"));
        title.getStyleClass().add("room-card-title");

        Label subtitle = new Label(t("rooms.empty.subtitle"));
        subtitle.getStyleClass().add("room-card-subtitle");
        subtitle.setWrapText(true);

        VBox box = new VBox(8, title, subtitle);
        box.getStyleClass().add("room-card");
        box.setAlignment(Pos.CENTER_LEFT);

        return box;
    }

    private VBox crearTarjetaSala(SalasEstudioDAO.SalaEstudio sala) {
        int idUsuarioActual = obtenerIdUsuarioActual();
        boolean soyCreador = sala.esDelUsuario(idUsuarioActual);

        String tituloSala = sala.getTitulo() == null || sala.getTitulo().isBlank()
                ? t("rooms.untitled")
                : sala.getTitulo();

        Label titulo = new Label(tituloSala);
        titulo.getStyleClass().add("room-card-title");
        titulo.setWrapText(true);

        Label codigo = new Label(tf("rooms.card.code", sala.getId()));
        codigo.getStyleClass().add("room-card-subtitle");

        int totalParticipantes = sala.getTotalParticipantes();

        Label participantes = new Label(
                totalParticipantes == 1
                        ? t("rooms.card.oneParticipant")
                        : tf("rooms.card.participants", totalParticipantes)
        );
        participantes.getStyleClass().add("room-card-subtitle");

        String estadoTexto = sala.getEstado() == null || sala.getEstado().isBlank()
                ? t("rooms.status.disconnected")
                : sala.getEstado();

        Label estado = new Label(estadoTexto);
        estado.getStyleClass().add("room-card-subtitle");

        Button entrarBtn = new Button(t("rooms.enter"));
        entrarBtn.getStyleClass().add("room-enter-btn");
        entrarBtn.setCursor(Cursor.HAND);
        entrarBtn.setOnAction(event -> abrirSalaDeChat(sala.getId(), tituloSala));

        Button addParticipantBtn = new Button(t("rooms.addPerson"));
        addParticipantBtn.getStyleClass().add("room-secondary-btn");
        addParticipantBtn.setCursor(Cursor.HAND);
        addParticipantBtn.setVisible(soyCreador);
        addParticipantBtn.setManaged(soyCreador);
        addParticipantBtn.setOnAction(event -> abrirDialogoAgregarParticipante(sala));

        Button deleteRoomBtn = new Button(t("rooms.delete.button"));
        deleteRoomBtn.getStyleClass().add("room-danger-btn");
        deleteRoomBtn.setCursor(Cursor.HAND);
        deleteRoomBtn.setVisible(soyCreador);
        deleteRoomBtn.setManaged(soyCreador);
        deleteRoomBtn.setOnAction(event -> confirmarEliminarSala(sala));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, titulo, spacer, entrarBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox metaRow = new HBox(12, codigo, participantes, estado);
        metaRow.setAlignment(Pos.CENTER_LEFT);

        HBox actions = new HBox(10, addParticipantBtn, deleteRoomBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(10, header, metaRow, actions);
        card.getStyleClass().add("room-card");
        card.setCursor(Cursor.HAND);

        card.setOnMouseClicked(event -> {
            Node target = (Node) event.getTarget();

            if (target instanceof Button) {
                return;
            }

            abrirSalaDeChat(sala.getId(), tituloSala);
        });

        return card;
    }

    @FXML
    private void onCreateRoom(ActionEvent event) {
        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual == -1) {
            showCustomAlert(
                    t("rooms.error.invalidSessionTitle"),
                    t("rooms.error.currentUser")
            );
            return;
        }

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(t("rooms.create.dialogTitle"));
        dialog.setHeaderText(null);

        ButtonType crearButtonType = new ButtonType(t("common.create"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelarButtonType = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);

        dialog.getDialogPane().getButtonTypes().addAll(crearButtonType, cancelarButtonType);

        aplicarEstiloDialog(dialog);

        Label title = new Label(t("rooms.create.title"));
        title.getStyleClass().add("rooms-modal-title");

        Label subtitle = new Label(t("rooms.create.subtitle"));
        subtitle.getStyleClass().add("rooms-modal-subtitle");
        subtitle.setWrapText(true);

        TextField tituloField = new TextField();
        tituloField.setPromptText(t("rooms.create.placeholder"));
        tituloField.getStyleClass().add("rooms-modal-field");

        VBox content = new VBox(12, title, subtitle, tituloField);
        content.setPadding(new Insets(18));
        dialog.getDialogPane().setContent(content);

        Node crearButton = dialog.getDialogPane().lookupButton(crearButtonType);
        crearButton.setDisable(true);

        tituloField.textProperty().addListener((obs, oldValue, newValue) ->
                crearButton.setDisable(newValue == null || newValue.trim().isEmpty())
        );

        dialog.setResultConverter(button -> {
            if (button == crearButtonType) {
                return tituloField.getText() == null ? "" : tituloField.getText().trim();
            }

            return null;
        });

        dialog.showAndWait().ifPresent(titulo -> {
            if (titulo.isBlank()) {
                return;
            }

            String codigo = generarCodigoSala(titulo);

            boolean creada = salasDAO.crearSala(codigo, titulo, idUsuarioActual);

            if (creada) {
                reload();
                showCustomAlert(
                        t("rooms.success.createdTitle"),
                        tf("rooms.success.createdMessage", codigo)
                );
            } else {
                showCustomAlert(
                        t("common.error"),
                        t("rooms.error.createFailed")
                );
            }
        });
    }

    private void confirmarEliminarSala(SalasEstudioDAO.SalaEstudio sala) {
        if (sala == null) {
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual == -1) {
            showCustomAlert(
                    t("rooms.error.invalidSessionTitle"),
                    t("rooms.error.currentUser")
            );
            return;
        }

        if (!sala.esDelUsuario(idUsuarioActual)) {
            showCustomAlert(
                    t("rooms.error.accessDeniedTitle"),
                    t("rooms.error.onlyCreatorCanDelete")
            );
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(t("rooms.delete.title"));
        alert.setHeaderText(tf("rooms.delete.header", sala.getTitulo()));
        alert.setContentText(t("rooms.delete.content"));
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

            boolean eliminada = salasDAO.eliminarSala(sala.getId(), idUsuarioActual);

            if (eliminada) {
                reload();

                showCustomAlert(
                        t("rooms.success.deletedTitle"),
                        t("rooms.success.deletedMessage")
                );
            } else {
                showCustomAlert(
                        t("common.error"),
                        t("rooms.error.deleteFailed")
                );
            }
        });
    }

    private void abrirDialogoAgregarParticipante(SalasEstudioDAO.SalaEstudio sala) {
        if (sala == null) {
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (!sala.esDelUsuario(idUsuarioActual)) {
            showCustomAlert(
                    t("rooms.error.accessDeniedTitle"),
                    t("rooms.error.onlyCreatorCanAdd")
            );
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(t("rooms.add.dialogTitle"));
        dialog.setHeaderText(tf("rooms.add.header", sala.getTitulo()));
        dialog.setContentText(t("rooms.add.emailLabel"));

        aplicarEstiloDialog(dialog);

        dialog.showAndWait().ifPresent(correo -> {
            String correoLimpio = correo == null ? "" : correo.trim();

            if (correoLimpio.isBlank()) {
                showCustomAlert(
                        t("rooms.error.emptyEmailTitle"),
                        t("rooms.error.emptyEmailMessage")
                );
                return;
            }

            Optional<Integer> idInvitadoOpt = usuarioDAO.obtenerIdPorCorreo(correoLimpio);

            if (idInvitadoOpt.isEmpty()) {
                showCustomAlert(
                        t("rooms.error.userNotFoundTitle"),
                        t("rooms.error.userNotFoundMessage")
                );
                return;
            }

            int idInvitado = idInvitadoOpt.get();

            if (idInvitado == idUsuarioActual) {
                showCustomAlert(
                        t("rooms.error.alreadyParticipantTitle"),
                        t("rooms.error.cannotAddSelf")
                );
                return;
            }

            boolean agregado = salasDAO.agregarParticipante(sala.getId(), idInvitado);

            if (agregado) {
                reload();
                showCustomAlert(
                        t("rooms.success.participantAddedTitle"),
                        t("rooms.success.participantAddedMessage")
                );
            } else {
                showCustomAlert(
                        t("common.error"),
                        t("rooms.error.addParticipantFailed")
                );
            }
        });
    }

    private void abrirSalaDeChat(String idSala, String nombreSala) {
        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual == -1) {
            showCustomAlert(
                    t("rooms.error.invalidSessionTitle"),
                    t("rooms.error.currentUser")
            );
            return;
        }

        SalasEstudioDAO.SalaEstudio salaAutorizada =
                salasDAO.buscarPorIdParaUsuario(idSala, idUsuarioActual);

        if (salaAutorizada == null) {
            showCustomAlert(
                    t("rooms.error.accessDeniedTitle"),
                    t("rooms.error.notInRoom")
            );
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/example/takeanote/views/chat/salaChat.fxml"),
                    bundle
            );

            Parent root = loader.load();

            SalaChatController controller = loader.getController();

            if (controller != null) {
                controller.setRoomData(idSala, nombreSala);
            }

            Stage stage = (Stage) roomsContainer.getScene().getWindow();
            Scene scene = new Scene(root, 1100, 700);

            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/app.css")
                    .toExternalForm();

            scene.getStylesheets().add(css);

            stage.setScene(scene);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            showCustomAlert(
                    t("common.error"),
                    t("rooms.error.openChatFailed")
            );
        } catch (Exception e) {
            e.printStackTrace();
            showCustomAlert(
                    t("common.error"),
                    t("rooms.error.openChatUnexpected")
            );
        }
    }

    private int obtenerIdUsuarioActual() {
        User usuario = Session.getUser();

        if (usuario == null) {
            return -1;
        }

        try {
            return Math.toIntExact(usuario.getId());
        } catch (Exception e) {
            return -1;
        }
    }

    private String generarCodigoSala(String titulo) {
        String base = titulo == null ? "SAL" : titulo.trim();

        base = base
                .toUpperCase(appLocale)
                .replaceAll("[^A-Z0-9]", "");

        if (base.length() >= 3) {
            base = base.substring(0, 3);
        } else {
            base = (base + "XXX").substring(0, 3);
        }

        int numero = (int) (Math.random() * 900) + 100;

        return base + numero;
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

    private String t(String key) {
        if (bundle == null) {
            return key;
        }

        return bundle.containsKey(key) ? bundle.getString(key) : key;
    }

    private String tf(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }
}