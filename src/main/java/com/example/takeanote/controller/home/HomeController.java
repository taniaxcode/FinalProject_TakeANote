package com.example.takeanote.controller.home;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.Session;
import com.example.takeanote.dao.AsignaturaDAO;
import com.example.takeanote.dao.calendario.CalendarioDAO;
import com.example.takeanote.dao.chat.ChatDAO;
import com.example.takeanote.dao.home.HorarioDAO;
import com.example.takeanote.dao.home.TareaDAO;
import com.example.takeanote.model.calendario.Calendario;
import com.example.takeanote.controller.LayoutController;
import com.example.takeanote.model.chat.MensajeHome;
import com.example.takeanote.model.home.Horario;
import com.example.takeanote.model.home.Tarea;
import com.example.takeanote.model.login.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.Label;
import com.example.takeanote.theme.LanguageManager;
import java.text.MessageFormat;
import java.util.ResourceBundle;


import com.example.takeanote.model.home.BibliotecaItem;
import com.example.takeanote.model.home.TipoBiblioteca;
import com.example.takeanote.service.home.BibliotecaService;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;


public class HomeController {

    @FXML private GridPane scheduleGrid;
    @FXML private VBox dailyRemindersList;
    @FXML private VBox messagesList;
    @FXML private Label messagesCountBadge;
    @FXML private Label messagesCounterLabel;
    @FXML private FlowPane resourcesFlow;
    @FXML private GridPane libraryGrid;
    @FXML private WebView spotifyWebView;

    @FXML private Label todayDateLabel;
    @FXML private Label tasksCountLabel;
    @FXML private Label deliveriesCountLabel;
    @FXML private Label subjectsCountLabel;
    @FXML private VBox weeklySummaryList;
    @FXML private Label welcomeLabel;
    private LayoutController layoutController;
    private ResourceBundle bundle;
    private Locale appLocale;

    private final BibliotecaService bibliotecaService = new BibliotecaService();
    private final ChatDAO chatDAO = new ChatDAO();

    private final AsignaturaDAO asignaturaDAO = new AsignaturaDAO();

    private static final double SCHEDULE_HOUR_WIDTH = 82;
    private static final double SCHEDULE_DAY_WIDTH = 108;
    private static final double SCHEDULE_CELL_HEIGHT = 44;
    private static final double SCHEDULE_HEADER_HEIGHT = 32;

    private String[] obtenerCabecerasHorario() {
        return new String[] {
                t("home.schedule.hours"),
                t("calendar.day.monday").toUpperCase(appLocale),
                t("calendar.day.tuesday").toUpperCase(appLocale),
                t("calendar.day.wednesday").toUpperCase(appLocale),
                t("calendar.day.thursday").toUpperCase(appLocale),
                t("calendar.day.friday").toUpperCase(appLocale),
                t("calendar.day.saturday").toUpperCase(appLocale),
                t("calendar.day.sunday").toUpperCase(appLocale)
        };
    }
    private final List<String> hours = new ArrayList<>();
    private final Set<String> occupiedCells = new HashSet<>();
    private final Locale localeES = new Locale("es", "ES");

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        appLocale = LanguageManager.getLocale();

        Locale.setDefault(Locale.Category.FORMAT, appLocale);
        Locale.setDefault(Locale.Category.DISPLAY, appLocale);

        actualizarSaludoUsuario();
        cargarHorasBaseSinBD();
        buildScheduleSinBD();

        cargarFechaHoy();
        cargarBibliotecaDemo();
        cargarSpotify();

        pintarCargandoHome();

        cargarHomeDesdeBDEnSegundoPlano();
    }

    private void actualizarSaludoUsuario() {
        String nombre = SessionManager.getNombre();

        if ((nombre == null || nombre.isBlank() || nombre.contains("@"))
                && Session.getUser() != null) {
            nombre = Session.getUser().getNombre();
        }

        if (nombre == null || nombre.isBlank() || nombre.contains("@")) {
            nombre = "usuario";
        }

        welcomeLabel.setText(tf("home.welcomeUser", nombre));    }

    private void cargarHorasBaseSinBD() {
        hours.clear();

        hours.addAll(List.of(
                "08:00 - 09:00",
                "09:00 - 10:00",
                "10:00 - 11:00",
                "11:00 - 12:00",
                "12:00 - 13:00",
                "13:00 - 14:00",
                "14:00 - 15:00",
                "15:00 - 16:00",
                "16:00 - 17:00",
                "18:00 - 19:00",
                "19:00 - 20:00",
                "20:00 - 21:00"
        ));
    }

    private void buildScheduleSinBD() {
        if (scheduleGrid == null) {
            return;
        }

        scheduleGrid.getChildren().clear();
        scheduleGrid.getColumnConstraints().clear();
        scheduleGrid.getRowConstraints().clear();
        occupiedCells.clear();

        construirColumnasHorario();
        construirFilasHorario();
        construirCabecerasHorario();
        construirHorasHorario();
        crearCeldasVaciasClicables();
    }

    private void pintarCargandoHome() {
        if (dailyRemindersList != null) {
            dailyRemindersList.getChildren().clear();
            dailyRemindersList.getChildren().add(crearRecordatorioItem(
                    t("home.loading"),
                    t("home.reminders.loadingMeta"),
                    t("home.reminders.wait"),
                    "reminder-priority-progress"
            ));
        }

        if (weeklySummaryList != null) {
            weeklySummaryList.getChildren().clear();
            weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                    t("home.summary.loading")
            ));
        }

        if (messagesList != null) {
            messagesList.getChildren().clear();
            messagesList.getChildren().add(crearMensajeItem(
                    "💬",
                    t("home.messages.loadingTitle"),
                    t("home.messages.loadingPreview"),
                    ""
            ));
        }

        if (messagesCountBadge != null) {
            messagesCountBadge.setText("0");
        }

        if (messagesCounterLabel != null) {
            messagesCounterLabel.setText(t("home.loading"));
        }

        if (tasksCountLabel != null) {
            tasksCountLabel.setText("0");
        }

        if (deliveriesCountLabel != null) {
            deliveriesCountLabel.setText("0");
        }

        if (subjectsCountLabel != null) {
            subjectsCountLabel.setText("0");
        }
    }

    private void cargarHomeDesdeBDEnSegundoPlano() {
        Thread hilo = new Thread(() -> {
            try {
                int idUsuario = obtenerIdUsuarioActual();

                if (idUsuario == -1) {
                    javafx.application.Platform.runLater(() ->
                            mostrarError("No se pudo identificar al usuario actual.")
                    );
                    return;
                }

                cargarHorasDesdeHorarioBD();

                javafx.application.Platform.runLater(() -> {
                    buildSchedule();
                    cargarRecordatoriosDiarios();
                    cargarMensajesRecientes();
                    cargarAsignaturasAccesoRapido();
                    cargarResumenSemanal();
                });

            } catch (Exception e) {
                e.printStackTrace();

                javafx.application.Platform.runLater(() ->
                        mostrarError("No se pudo cargar toda la información del inicio.")
                );
            }
        }, "takeanote-cargar-home");

        hilo.setDaemon(true);
        hilo.start();
    }

    public void setLayoutController(LayoutController layoutController) {
        this.layoutController = layoutController;
    }

    /* =========================================================
       HORARIO
       ========================================================= */

    private void cargarHorasDesdeHorarioBD() {
        hours.clear();

        TreeMap<LocalTime, String> tramos = new TreeMap<>();

        List<String> tramosBase = List.of(
                "08:00 - 09:00",
                "09:00 - 10:00",
                "10:00 - 11:00",
                "11:00 - 12:00",
                "12:00 - 13:00",
                "13:00 - 14:00",
                "14:00 - 15:00",
                "15:00 - 16:00",
                "16:00 - 17:00",
                "18:00 - 19:00",
                "19:00 - 20:00",
                "20:00 - 21:00"
        );

        for (String tramo : tramosBase) {
            LocalTime inicio = LocalTime.parse(tramo.split(" - ")[0].trim());
            tramos.put(inicio, tramo);
        }

        try {
            HorarioDAO dao = new HorarioDAO();
            List<Horario> horarios = dao.obtenerHorario(obtenerIdUsuarioActual());

            for (Horario item : horarios) {
                if (item.getHoraInicio() != null && item.getHoraFin() != null) {
                    String tramoReal = formatearHora(item.getHoraInicio()) + " - " + formatearHora(item.getHoraFin());
                    tramos.put(item.getHoraInicio(), tramoReal);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudieron cargar las horas del horario.");
        }

        hours.addAll(tramos.values());
    }

    private void buildSchedule() {
        if (scheduleGrid == null) {
            return;
        }

        scheduleGrid.getChildren().clear();
        scheduleGrid.getColumnConstraints().clear();
        scheduleGrid.getRowConstraints().clear();
        occupiedCells.clear();

        construirColumnasHorario();
        construirFilasHorario();
        construirCabecerasHorario();
        construirHorasHorario();

        cargarHorarioDesdeBDEnSegundoPlano();
        crearCeldasVaciasClicables();
    }
    private void cargarHorarioDesdeBDEnSegundoPlano() {
        Thread hilo = new Thread(() -> {
            try {
                HorarioDAO horarioDAO = new HorarioDAO();
                List<Horario> horarios = horarioDAO.obtenerHorario(obtenerIdUsuarioActual());

                javafx.application.Platform.runLater(() -> {
                    try {
                        for (Horario item : horarios) {
                            int col = convertirDiaAColumna(item.getDiaSemana());
                            int row = convertirTramoAFila(item.getHoraInicio(), item.getHoraFin());

                            if (col != -1 && row != -1) {
                                occupiedCells.add(col + "-" + row);
                                putSubject(item, col, row);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();

                javafx.application.Platform.runLater(() ->
                        mostrarError("No se pudo cargar el horario desde la base de datos.")
                );
            }
        }, "takeanote-cargar-horario-home");

        hilo.setDaemon(true);
        hilo.start();
    }
    private void construirColumnasHorario() {
        String[] headers = obtenerCabecerasHorario();

        for (int i = 0; i < headers.length; i++) {            ColumnConstraints cc = new ColumnConstraints();
            cc.setHgrow(Priority.NEVER);
            cc.setHalignment(HPos.CENTER);

            if (i == 0) {
                cc.setMinWidth(SCHEDULE_HOUR_WIDTH);
                cc.setPrefWidth(SCHEDULE_HOUR_WIDTH);
                cc.setMaxWidth(SCHEDULE_HOUR_WIDTH);
            } else {
                cc.setMinWidth(SCHEDULE_DAY_WIDTH);
                cc.setPrefWidth(SCHEDULE_DAY_WIDTH);
                cc.setMaxWidth(SCHEDULE_DAY_WIDTH);
            }

            scheduleGrid.getColumnConstraints().add(cc);
        }
    }

    private void construirFilasHorario() {
        RowConstraints headerRow = new RowConstraints();
        headerRow.setMinHeight(SCHEDULE_HEADER_HEIGHT);
        headerRow.setPrefHeight(SCHEDULE_HEADER_HEIGHT);
        headerRow.setMaxHeight(SCHEDULE_HEADER_HEIGHT);
        headerRow.setVgrow(Priority.NEVER);
        scheduleGrid.getRowConstraints().add(headerRow);

        for (int i = 0; i < hours.size(); i++) {
            RowConstraints row = new RowConstraints();
            row.setMinHeight(SCHEDULE_CELL_HEIGHT);
            row.setPrefHeight(SCHEDULE_CELL_HEIGHT);
            row.setMaxHeight(SCHEDULE_CELL_HEIGHT);
            row.setVgrow(Priority.NEVER);
            scheduleGrid.getRowConstraints().add(row);
        }
    }

    private void construirCabecerasHorario() {
        String[] headers = obtenerCabecerasHorario();

        for (int col = 0; col < headers.length; col++) {
            Label header = makeCell(headers[col], "schedule-header-cell");

            if (col == 0) {
                header.getStyleClass().add("schedule-hours-header-cell");
                aplicarTamanoCelda(header, SCHEDULE_HOUR_WIDTH, SCHEDULE_HEADER_HEIGHT);
            } else {
                aplicarTamanoCelda(header, SCHEDULE_DAY_WIDTH, SCHEDULE_HEADER_HEIGHT);
            }

            GridPane.setHgrow(header, Priority.NEVER);
            GridPane.setVgrow(header, Priority.NEVER);

            scheduleGrid.add(header, col, 0);
        }
    }

    private void construirHorasHorario() {
        for (int row = 0; row < hours.size(); row++) {
            Label hour = makeCell(hours.get(row), "schedule-time-cell");
            aplicarTamanoCelda(hour, SCHEDULE_HOUR_WIDTH, SCHEDULE_CELL_HEIGHT);

            hour.setCursor(Cursor.HAND);

            GridPane.setHgrow(hour, Priority.NEVER);
            GridPane.setVgrow(hour, Priority.NEVER);

            final int fila = row;
            hour.setOnMouseClicked(event -> abrirEdicionBloqueHorario(fila));

            scheduleGrid.add(hour, 0, row + 1);
        }
    }


    private void crearCeldasVaciasClicables() {
        for (int row = 1; row <= hours.size(); row++) {
            for (int col = 1; col <= 7; col++) {
                String key = col + "-" + row;

                if (!occupiedCells.contains(key)) {
                    StackPane empty = new StackPane();
                    empty.getStyleClass().add("schedule-subject-cell");
                    aplicarTamanoCelda(empty, SCHEDULE_DAY_WIDTH, SCHEDULE_CELL_HEIGHT);

                    empty.setCursor(Cursor.HAND);

                    GridPane.setHgrow(empty, Priority.NEVER);
                    GridPane.setVgrow(empty, Priority.NEVER);

                    final int finalCol = col;
                    final int finalRow = row;

                    empty.setOnMouseClicked(event -> abrirCrearHorario(finalCol, finalRow));

                    scheduleGrid.add(empty, col, row);
                }
            }
        }
    }

    private void putSubject(Horario item, int col, int row) {
        String texto = item.getNombreBloque();

        if (item.getAula() != null && !item.getAula().isBlank()) {
            texto += "\n" + item.getAula();
        }

        Label subject = makeCell(texto, "schedule-subject-cell");
        subject.getStyleClass().add("schedule-subject-text");

        int colorIndex = ((col + row) % 4) + 1;
        subject.getStyleClass().add("schedule-subject-soft-" + colorIndex);

        aplicarTamanoCelda(subject, SCHEDULE_DAY_WIDTH, SCHEDULE_CELL_HEIGHT);

        subject.setCursor(Cursor.HAND);

        GridPane.setHgrow(subject, Priority.NEVER);
        GridPane.setVgrow(subject, Priority.NEVER);

        subject.setOnMouseClicked(event -> abrirEdicionHorario(item));

        scheduleGrid.add(subject, col, row);
    }

    private void abrirCrearHorario(int col, int row) {
        String dia = convertirColumnaADia(col);
        String horaInicioTexto = obtenerHoraInicioDesdeFila(row);
        String horaFinTexto = obtenerHoraFinDesdeFila(row);

        TextInputDialog dialogNombre = new TextInputDialog("");
        dialogNombre.setTitle(t("home.schedule.newSubject"));
        dialogNombre.setHeaderText(tf("home.schedule.createBlockIn", obtenerDiaVisible(col), horaInicioTexto, horaFinTexto));
        dialogNombre.setContentText(t("home.schedule.blockName"));
        aplicarEstiloDialog(dialogNombre);

        Optional<String> resultadoNombre = dialogNombre.showAndWait();

        if (resultadoNombre.isEmpty() || resultadoNombre.get().isBlank()) {
            return;
        }

        TextInputDialog dialogAula = new TextInputDialog("");
        dialogAula.setTitle(t("home.schedule.newSubject"));
        dialogAula.setHeaderText(t("home.schedule.createBlock"));
        dialogAula.setContentText(t("home.schedule.classroom"));
        aplicarEstiloDialog(dialogAula);

        Optional<String> resultadoAula = dialogAula.showAndWait();

        if (resultadoAula.isEmpty()) {
            return;
        }

        try {
            LocalTime horaInicio = LocalTime.parse(horaInicioTexto);
            LocalTime horaFin = LocalTime.parse(horaFinTexto);

            HorarioDAO dao = new HorarioDAO();

            boolean insertado = dao.insertarHorario(
                    dia,
                    horaInicio,
                    horaFin,
                    resultadoNombre.get().trim(),
                    resultadoAula.get().trim(),
                    obtenerIdUsuarioActual()
            );

            if (insertado) {
                cargarHorasDesdeHorarioBD();
                buildSchedule();
            } else {
                mostrarError("No se pudo crear el bloque.");
            }

        } catch (DateTimeParseException e) {
            mostrarError("Las horas del bloque no son válidas.");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo crear el bloque en la base de datos.");
        }
    }

    private String obtenerDiaVisible(int col) {
        return switch (col) {
            case 1 -> t("calendar.day.monday");
            case 2 -> t("calendar.day.tuesday");
            case 3 -> t("calendar.day.wednesday");
            case 4 -> t("calendar.day.thursday");
            case 5 -> t("calendar.day.friday");
            case 6 -> t("calendar.day.saturday");
            case 7 -> t("calendar.day.sunday");
            default -> "";
        };
    }

    private void prepararDatePickerHome(DatePicker datePicker) {
        if (datePicker == null) {
            return;
        }

        if (!datePicker.getStyleClass().contains("home-modal-date")) {
            datePicker.getStyleClass().add("home-modal-date");
        }

        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);

                if (empty || date == null) {
                    setText(null);
                    setStyle("""
                        -fx-background-color: #f4f4f5;
                        -fx-text-fill: #111827;
                        -fx-opacity: 1;
                        """);
                    return;
                }

                setStyle("""
                    -fx-background-color: #f4f4f5;
                    -fx-text-fill: #111827;
                    -fx-font-weight: 800;
                    -fx-opacity: 1;
                    """);

                if (date.equals(LocalDate.now())) {
                    setStyle("""
                        -fx-background-color: #f4f4f5;
                        -fx-text-fill: #0f75bc;
                        -fx-font-weight: 900;
                        -fx-opacity: 1;
                        """);
                }

                if (date.equals(picker.getValue())) {
                    setStyle("""
                        -fx-background-color: #c7d2fe;
                        -fx-text-fill: #111827;
                        -fx-font-weight: 900;
                        -fx-opacity: 1;
                        """);
                }
            }
        });
    }

    private void abrirEdicionHorario(Horario item) {
        if (item == null) {
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(t("home.schedule.editSubject"));
        dialog.setHeaderText(t("home.schedule.editBlock"));

        ButtonType eliminarButtonType = new ButtonType("🗑 " + t("common.delete"), ButtonBar.ButtonData.LEFT);
        ButtonType guardarButtonType = new ButtonType(t("common.save"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelarButtonType = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);

        dialog.getDialogPane().getButtonTypes().setAll(
                eliminarButtonType,
                cancelarButtonType,
                guardarButtonType
        );

        Label nombreLabel = new Label(t("home.schedule.blockName"));
        TextField nombreField = new TextField(item.getNombreBloque() == null ? "" : item.getNombreBloque());
        nombreField.setPromptText(t("home.schedule.blockName"));

        Label aulaLabel = new Label(t("home.schedule.classroom"));
        TextField aulaField = new TextField(item.getAula() == null ? "" : item.getAula());
        aulaField.setPromptText(t("home.schedule.classroom"));

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(120);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);

        form.getColumnConstraints().addAll(labelCol, fieldCol);

        form.add(nombreLabel, 0, 0);
        form.add(nombreField, 1, 0);

        form.add(aulaLabel, 0, 1);
        form.add(aulaField, 1, 1);

        dialog.getDialogPane().setContent(form);

        aplicarEstiloDialog(dialog);

        Button guardarButton = (Button) dialog.getDialogPane().lookupButton(guardarButtonType);
        Button eliminarButton = (Button) dialog.getDialogPane().lookupButton(eliminarButtonType);

        if (guardarButton != null) {
            guardarButton.setDisable(nombreField.getText() == null || nombreField.getText().trim().isEmpty());
        }

        if (eliminarButton != null) {
            eliminarButton.getStyleClass().add("schedule-dialog-danger-button");
        }

        nombreField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (guardarButton != null) {
                guardarButton.setDisable(newValue == null || newValue.trim().isEmpty());
            }
        });

        Optional<ButtonType> resultado = dialog.showAndWait();

        if (resultado.isEmpty()) {
            return;
        }

        if (resultado.get() == eliminarButtonType) {
            eliminarBloqueHorario(item);
            return;
        }

        if (resultado.get() != guardarButtonType) {
            return;
        }

        String nuevoNombre = nombreField.getText() == null ? "" : nombreField.getText().trim();
        String nuevaAula = aulaField.getText() == null ? "" : aulaField.getText().trim();

        if (nuevoNombre.isBlank()) {
            mostrarError("El nombre del bloque no puede estar vacío.");
            return;
        }

        try {
            HorarioDAO dao = new HorarioDAO();

            boolean actualizado = dao.actualizarHorario(
                    item.getId(),
                    nuevoNombre,
                    nuevaAula,
                    item.getHoraInicio(),
                    item.getHoraFin(),
                    obtenerIdUsuarioActual()
            );

            if (actualizado) {
                cargarHorasDesdeHorarioBD();
                buildSchedule();
            } else {
                mostrarError("No se pudo actualizar el bloque.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo actualizar el bloque en la base de datos.");
        }
    }
    private void eliminarBloqueHorario(Horario item) {
        if (item == null) {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(t("home.schedule.deleteBlockTitle"));
        alert.setHeaderText(t("home.schedule.deleteBlockHeader"));
        alert.setContentText(item.getNombreBloque());
        alert.setGraphic(null);

        ButtonType eliminarButtonType = new ButtonType("🗑 " + t("common.delete"), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelarButtonType = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(eliminarButtonType, cancelarButtonType);

        aplicarEstiloDialog(alert);

        Button eliminarButton = (Button) alert.getDialogPane().lookupButton(eliminarButtonType);

        if (eliminarButton != null) {
            eliminarButton.getStyleClass().add("schedule-dialog-danger-button");
        }

        Optional<ButtonType> resultado = alert.showAndWait();

        if (resultado.isEmpty() || resultado.get() != eliminarButtonType) {
            return;
        }

        try {
            HorarioDAO dao = new HorarioDAO();

            boolean eliminado = dao.eliminarHorario(
                    item.getId(),
                    obtenerIdUsuarioActual()
            );

            if (eliminado) {
                cargarHorasDesdeHorarioBD();
                buildSchedule();
            } else {
                mostrarError("No se pudo eliminar el bloque horario.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo eliminar el bloque horario en la base de datos.");
        }
    }
    private void abrirEdicionBloqueHorario(int index) {
        if (index < 0 || index >= hours.size()) {
            return;
        }

        String bloqueActual = hours.get(index);

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Editar bloque horario");
        dialog.setHeaderText("Editar tramo horario");

        ButtonType guardarButtonType = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType eliminarButtonType = new ButtonType("🗑 Eliminar", ButtonBar.ButtonData.LEFT);
        ButtonType cancelarButtonType = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        dialog.getDialogPane().getButtonTypes().setAll(
                eliminarButtonType,
                cancelarButtonType,
                guardarButtonType
        );

        Label label = new Label("Nuevo horario (HH:mm - HH:mm):");

        TextField horarioField = new TextField(bloqueActual);
        horarioField.setPromptText("Ej: 15:20 - 16:15");

        VBox content = new VBox(10, label, horarioField);
        content.setPadding(new Insets(12));

        dialog.getDialogPane().setContent(content);

        aplicarEstiloDialog(dialog);

        Button guardarButton = (Button) dialog.getDialogPane().lookupButton(guardarButtonType);
        Button eliminarButton = (Button) dialog.getDialogPane().lookupButton(eliminarButtonType);

        if (guardarButton != null) {
            guardarButton.setDisable(horarioField.getText() == null || horarioField.getText().trim().isEmpty());
        }

        if (eliminarButton != null) {
            eliminarButton.getStyleClass().add("schedule-dialog-danger-button");
        }

        horarioField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (guardarButton != null) {
                guardarButton.setDisable(newValue == null || newValue.trim().isEmpty());
            }
        });

        dialog.setResultConverter(button -> {
            if (button == eliminarButtonType) {
                return "__DELETE__";
            }

            if (button == guardarButtonType) {
                return horarioField.getText() == null ? "" : horarioField.getText().trim();
            }

            return null;
        });

        Optional<String> resultado = dialog.showAndWait();

        if (resultado.isEmpty()) {
            return;
        }

        if ("__DELETE__".equals(resultado.get())) {
            eliminarBloqueVisual(index);
            return;
        }

        String nuevoBloque = resultado.get().trim();

        if (nuevoBloque.isBlank()) {
            return;
        }

        if (!esFormatoBloqueValido(nuevoBloque)) {
            mostrarError("Formato no válido. Usa este formato: 15:20 - 16:15");
            return;
        }

        try {
            String[] partesNuevas = nuevoBloque.split(" - ");
            LocalTime inicioNuevo = LocalTime.parse(partesNuevas[0].trim());
            LocalTime finNuevo = LocalTime.parse(partesNuevas[1].trim());

            if (!finNuevo.isAfter(inicioNuevo)) {
                mostrarError("La hora final debe ser mayor que la hora inicial.");
                return;
            }

            hours.set(index, nuevoBloque);
            buildSchedule();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo modificar el tramo horario.");
        }
    }
    private void eliminarBloqueVisual(int index) {
        if (index < 0 || index >= hours.size()) {
            return;
        }

        hours.remove(index);
        buildSchedule();
    }
    /* =========================================================
       RECORDATORIOS DIARIOS
       ========================================================= */

    private void cargarRecordatoriosDiarios() {
        if (dailyRemindersList == null) {
            return;
        }

        dailyRemindersList.getChildren().clear();

        cargarTareasDeHoyEnRecordatorios();
        cargarEventosDeHoyEnRecordatorios();

        if (dailyRemindersList.getChildren().isEmpty()) {
            dailyRemindersList.getChildren().add(crearRecordatorioItem(
                    t("home.reminders.emptyTitle"),
                    t("home.reminders.emptyMeta"),
                    t("home.reminders.free"),
                    "reminder-priority-progress"
            ));
        }
    }
    private void cargarTareasDeHoyEnRecordatorios() {
        try {
            TareaDAO tareaDAO = new TareaDAO();
            List<Tarea> tareas = tareaDAO.obtenerTareas(obtenerIdUsuarioActual());

            LocalDate hoy = LocalDate.now();

            tareas.stream()
                    .filter(tarea -> !esEstadoCompletado(tarea.getEstado()))
                    .filter(tarea -> esTareaDeHoy(tarea, hoy))
                    .sorted(Comparator
                            .comparing((Tarea tarea) -> tarea.getFechaFinal() == null)
                            .thenComparing(Tarea::getFechaFinal, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Tarea::getId, Comparator.reverseOrder()))
                    .forEach(tarea -> dailyRemindersList.getChildren().add(crearRecordatorioItem(
                            obtenerTituloTarea(tarea),
                            obtenerMetaTareaHoy(tarea),
                            obtenerEstadoVisible(tarea),
                            obtenerClaseEstadoTarea(tarea)
                    )));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cargarEventosDeHoyEnRecordatorios() {
        try {
            CalendarioDAO calendarioDAO = new CalendarioDAO();
            LocalDate hoy = LocalDate.now();

            Map<LocalDate, List<Calendario>> eventosPorFecha =
                    calendarioDAO.obtenerEventosEntreFechas(hoy, hoy, obtenerIdUsuarioActual());

            List<Calendario> eventosHoy = eventosPorFecha.get(hoy);

            if (eventosHoy == null || eventosHoy.isEmpty()) {
                return;
            }

            eventosHoy.stream()
                    .sorted(Comparator.comparing(
                            Calendario::getHora,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ))
                    .forEach(evento -> dailyRemindersList.getChildren().add(crearRecordatorioItem(
                            obtenerTituloEvento(evento),
                            obtenerMetaEvento(evento),
                            "Evento",
                            "reminder-priority-progress"
                    )));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* =========================================================
       RESUMEN SEMANAL
       ========================================================= */

    private void cargarResumenSemanal() {
        Thread hilo = new Thread(() -> {
            try {
                LocalDate hoy = LocalDate.now();
                LocalDate inicioSemana = obtenerInicioSemana(hoy);
                LocalDate finSemana = inicioSemana.plusDays(6);

                long tareasSemana = contarTareasDeSemana(inicioSemana, finSemana);
                long eventosSemana = contarEventosDeSemana(inicioSemana, finSemana);
                long totalSemana = tareasSemana + eventosSemana;

                javafx.application.Platform.runLater(() -> {
                    if (tasksCountLabel != null) {
                        tasksCountLabel.setText(String.valueOf(tareasSemana));
                    }

                    if (deliveriesCountLabel != null) {
                        deliveriesCountLabel.setText(String.valueOf(eventosSemana));
                    }

                    if (subjectsCountLabel != null) {
                        subjectsCountLabel.setText(String.valueOf(totalSemana));
                    }

                    cargarListaResumenSemanal(inicioSemana, finSemana);
                });

            } catch (Exception e) {
                e.printStackTrace();

                javafx.application.Platform.runLater(() -> {
                    if (weeklySummaryList != null) {
                        weeklySummaryList.getChildren().clear();
                        weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                                "No se pudo cargar el resumen semanal"
                        ));
                    }
                });
            }
        }, "takeanote-cargar-resumen-home");

        hilo.setDaemon(true);
        hilo.start();
    }
    
    private void cargarListaResumenSemanal(LocalDate inicioSemana, LocalDate finSemana) {
        if (weeklySummaryList == null) {
            return;
        }

        weeklySummaryList.getChildren().clear();

        try {
            TareaDAO tareaDAO = new TareaDAO();
            List<Tarea> tareas = tareaDAO.obtenerTareas(obtenerIdUsuarioActual());

            List<Tarea> tareasSemana = tareas.stream()
                    .filter(tarea -> !esEstadoCompletado(tarea.getEstado()))
                    .filter(tarea -> esTareaDentroDeRango(tarea, inicioSemana, finSemana))
                    .sorted(Comparator
                            .comparing((Tarea tarea) -> obtenerFechaPrincipalTarea(tarea),
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Tarea::getId, Comparator.reverseOrder()))
                    .toList();

            for (Tarea tarea : tareasSemana) {
                weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                        tf("home.summary.taskItem", obtenerTituloTarea(tarea), formatearFechaCorta(obtenerFechaPrincipalTarea(tarea)))                ));
            }

            CalendarioDAO calendarioDAO = new CalendarioDAO();

            Map<LocalDate, List<Calendario>> eventosPorFecha =
                    calendarioDAO.obtenerEventosEntreFechas(inicioSemana, finSemana, obtenerIdUsuarioActual());

            eventosPorFecha.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> {
                        LocalDate fecha = entry.getKey();

                        entry.getValue().stream()
                                .sorted(Comparator.comparing(
                                        Calendario::getHora,
                                        Comparator.nullsLast(Comparator.naturalOrder())
                                ))
                                .forEach(evento -> weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                                        tf("home.summary.eventItem", obtenerTituloEvento(evento), formatearFechaCorta(fecha))                                )));
                    });

            if (weeklySummaryList.getChildren().isEmpty()) {
                weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                        t("home.summary.empty")
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
            weeklySummaryList.getChildren().add(crearResumenSemanalLabel(
                    "No se pudo cargar el resumen semanal"
            ));
        }
    }

    private long contarTareasDeSemana(LocalDate inicioSemana, LocalDate finSemana) {
        try {
            TareaDAO tareaDAO = new TareaDAO();
            List<Tarea> tareas = tareaDAO.obtenerTareas(obtenerIdUsuarioActual());

            return tareas.stream()
                    .filter(tarea -> !esEstadoCompletado(tarea.getEstado()))
                    .filter(tarea -> esTareaDentroDeRango(tarea, inicioSemana, finSemana))
                    .count();

        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    private long contarEventosDeSemana(LocalDate inicioSemana, LocalDate finSemana) {
        try {
            CalendarioDAO calendarioDAO = new CalendarioDAO();

            Map<LocalDate, List<Calendario>> eventosPorFecha =
                    calendarioDAO.obtenerEventosEntreFechas(inicioSemana, finSemana, obtenerIdUsuarioActual());

            return eventosPorFecha.values()
                    .stream()
                    .mapToLong(List::size)
                    .sum();

        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /* =========================================================
       FORMULARIO - CREAR TAREA
       ========================================================= */

    private void abrirFormularioTareaRapida() {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);

        if (scheduleGrid != null && scheduleGrid.getScene() != null) {
            dialogStage.initOwner(scheduleGrid.getScene().getWindow());
        }

        dialogStage.setTitle(t("home.task.createTitle"));
        dialogStage.setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("home-modal-root");

        Label title = new Label(t("home.task.createTitle"));
        title.getStyleClass().add("home-modal-title");

        Label subtitle = new Label(t("home.task.createSubtitle"));
        subtitle.getStyleClass().add("home-modal-subtitle");
        subtitle.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(105);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);

        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Label tituloLabel = new Label(t("common.title"));
        tituloLabel.getStyleClass().add("home-modal-label");

        TextField tituloField = new TextField();
        tituloField.setPromptText(t("home.task.titlePrompt"));
        tituloField.getStyleClass().add("home-modal-field");

        Label asignaturaLabel = new Label(t("home.task.subject"));
        asignaturaLabel.getStyleClass().add("home-modal-label");

        ComboBox<AsignaturaHomeOption> asignaturaCombo = new ComboBox<>();
        asignaturaCombo.getItems().addAll(cargarAsignaturasParaHome());
        asignaturaCombo.setMaxWidth(Double.MAX_VALUE);
        asignaturaCombo.getStyleClass().add("home-modal-combo");

        if (!asignaturaCombo.getItems().isEmpty()) {
            asignaturaCombo.getSelectionModel().selectFirst();
        }

        Label prioridadLabel = new Label(t("tasks.priority"));
        prioridadLabel.getStyleClass().add("home-modal-label");

        ComboBox<PrioridadHomeOption> prioridadCombo = new ComboBox<>();
        prioridadCombo.getItems().addAll(
                new PrioridadHomeOption(t("tasks.priority.high"), "Alta"),
                new PrioridadHomeOption(t("tasks.priority.medium"), "Media"),
                new PrioridadHomeOption(t("tasks.priority.low"), "Baja")
        );
        prioridadCombo.getSelectionModel().select(1);
        prioridadCombo.setMaxWidth(Double.MAX_VALUE);
        prioridadCombo.getStyleClass().add("home-modal-combo");

        Label fechaLabel = new Label(t("home.task.dueDate"));
        fechaLabel.getStyleClass().add("home-modal-label");

        DatePicker fechaPicker = new DatePicker(LocalDate.now());
        fechaPicker.setMaxWidth(Double.MAX_VALUE);
        fechaPicker.getStyleClass().add("home-modal-date");
        prepararDatePickerHome(fechaPicker);

        Label horaLabel = new Label(t("home.task.deliveryTime"));
        horaLabel.getStyleClass().add("home-modal-label");

        ComboBox<String> horaCombo = new ComboBox<>();
        horaCombo.getItems().addAll(
                "08:00", "09:00", "10:00", "11:00",
                "12:00", "13:00", "14:00", "15:00",
                "16:00", "17:00", "18:00", "19:00",
                "20:00", "21:00", "22:00", "23:59"
        );
        horaCombo.setValue("23:59");
        horaCombo.setMaxWidth(Double.MAX_VALUE);
        horaCombo.getStyleClass().add("home-modal-combo");

        form.add(tituloLabel, 0, 0);
        form.add(tituloField, 1, 0);

        form.add(asignaturaLabel, 0, 1);
        form.add(asignaturaCombo, 1, 1);

        form.add(prioridadLabel, 0, 2);
        form.add(prioridadCombo, 1, 2);

        form.add(fechaLabel, 0, 3);
        form.add(fechaPicker, 1, 3);

        form.add(horaLabel, 0, 4);
        form.add(horaCombo, 1, 4);

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getStyleClass().add("home-modal-buttons");

        Button cancelBtn = new Button(t("common.cancel"));
        cancelBtn.getStyleClass().add("home-modal-secondary-button");

        Button saveBtn = new Button(t("home.task.save"));
        saveBtn.getStyleClass().add("home-modal-primary-button");

        cancelBtn.setOnAction(e -> dialogStage.close());

        saveBtn.setOnAction(e -> {
            String titulo = tituloField.getText() == null ? "" : tituloField.getText().trim();
            AsignaturaHomeOption asignatura = asignaturaCombo.getValue();
            PrioridadHomeOption prioridad = prioridadCombo.getValue();
            LocalDate fecha = fechaPicker.getValue();
            String horaTexto = horaCombo.getValue();

            if (titulo.isBlank()) {
                mostrarError(t("home.task.error.emptyTitle"));
                return;
            }

            if (asignatura == null) {
                mostrarError(t("home.task.error.noSubject"));
                return;
            }

            if (fecha == null) {
                mostrarError(t("home.task.error.noDate"));
                return;
            }

            if (horaTexto == null || horaTexto.isBlank()) {
                mostrarError(t("home.task.error.noDeliveryTime"));
                return;
            }

            LocalTime horaEntrega;

            try {
                horaEntrega = LocalTime.parse(horaTexto);
            } catch (Exception ex) {
                mostrarError(t("home.task.error.invalidDeliveryTime"));
                return;
            }

            String prioridadBD = prioridad == null ? "Media" : prioridad.getValorBD();

            try {
                TareaDAO tareaDAO = new TareaDAO();

                boolean creada = tareaDAO.insertarTarea(
                        titulo,
                        prioridadBD,
                        fecha.atTime(horaEntrega),
                        fecha,
                        t("tasks.status.pending"),
                        asignatura.getId(),
                        obtenerIdUsuarioActual()
                );

                if (creada) {
                    dialogStage.close();
                    cargarRecordatoriosDiarios();
                    cargarResumenSemanal();
                    mostrarInfo(t("home.task.success.created"));
                } else {
                    mostrarError(t("home.task.error.createFailed"));
                }

            } catch (Exception ex) {
                ex.printStackTrace();
                mostrarError(t("home.task.error.database"));
            }
        });
        buttons.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, subtitle, form, buttons);

        Scene scene = new Scene(root, 540, 440);
        aplicarCssHomeAEscena(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }

    private static class PrioridadHomeOption {
        private final String textoVisible;
        private final String valorBD;

        public PrioridadHomeOption(String textoVisible, String valorBD) {
            this.textoVisible = textoVisible;
            this.valorBD = valorBD;
        }

        public String getValorBD() {
            return valorBD;
        }

        @Override
        public String toString() {
            return textoVisible;
        }
    }
    /* =========================================================
       FORMULARIO - CREAR EVENTO
       ========================================================= */

    private void abrirFormularioEventoRapido() {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);

        if (scheduleGrid != null && scheduleGrid.getScene() != null) {
            dialogStage.initOwner(scheduleGrid.getScene().getWindow());
        }

        dialogStage.setTitle(t("home.event.createTitle"));
        dialogStage.setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("home-modal-root");

        Label title = new Label(t("home.event.createTitle"));
        title.getStyleClass().add("home-modal-title");

        Label subtitle = new Label(t("home.event.createSubtitle"));
        subtitle.getStyleClass().add("home-modal-subtitle");
        subtitle.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(105);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);

        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Label tituloLabel = new Label(t("common.title"));
        tituloLabel.getStyleClass().add("home-modal-label");

        TextField tituloField = new TextField();
        tituloField.setPromptText(t("home.event.titlePrompt"));
        tituloField.getStyleClass().add("home-modal-field");

        Label fechaLabel = new Label(t("common.date"));
        fechaLabel.getStyleClass().add("home-modal-label");

        DatePicker fechaPicker = new DatePicker(LocalDate.now());
        fechaPicker.setMaxWidth(Double.MAX_VALUE);
        fechaPicker.getStyleClass().add("home-modal-date");
        prepararDatePickerHome(fechaPicker);

        Label horaLabel = new Label(t("common.time"));
        horaLabel.getStyleClass().add("home-modal-label");

        ComboBox<String> horaCombo = new ComboBox<>();
        horaCombo.getItems().addAll(
                "08:00", "09:00", "10:00", "11:00",
                "12:00", "13:00", "14:00", "15:00",
                "16:00", "17:00", "18:00", "19:00",
                "20:00", "21:00"
        );
        horaCombo.setValue("08:00");
        horaCombo.setMaxWidth(Double.MAX_VALUE);
        horaCombo.getStyleClass().add("home-modal-combo");

        Label descripcionLabel = new Label(t("common.description"));
        descripcionLabel.getStyleClass().add("home-modal-label");

        TextArea descripcionArea = new TextArea();
        descripcionArea.setPromptText(t("home.event.descriptionPrompt"));
        descripcionArea.setPrefRowCount(4);
        descripcionArea.setWrapText(true);
        descripcionArea.getStyleClass().add("home-modal-area");

        form.add(tituloLabel, 0, 0);
        form.add(tituloField, 1, 0);

        form.add(fechaLabel, 0, 1);
        form.add(fechaPicker, 1, 1);

        form.add(horaLabel, 0, 2);
        form.add(horaCombo, 1, 2);

        form.add(descripcionLabel, 0, 3);
        form.add(descripcionArea, 1, 3);

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getStyleClass().add("home-modal-buttons");

        Button cancelBtn = new Button(t("common.cancel"));
        cancelBtn.getStyleClass().add("home-modal-secondary-button");

        Button saveBtn = new Button(t("home.event.save"));
        saveBtn.getStyleClass().add("home-modal-primary-button");

        cancelBtn.setOnAction(e -> dialogStage.close());

        saveBtn.setOnAction(e -> {
            String titulo = tituloField.getText() == null ? "" : tituloField.getText().trim();
            LocalDate fecha = fechaPicker.getValue();
            String horaTexto = horaCombo.getValue();
            String descripcion = descripcionArea.getText() == null ? "" : descripcionArea.getText().trim();

            if (titulo.isBlank()) {
                mostrarError(t("home.event.error.emptyTitle"));
                return;
            }

            if (fecha == null) {
                mostrarError(t("home.event.error.noDate"));
                return;
            }

            if (horaTexto == null || horaTexto.isBlank()) {
                mostrarError(t("home.event.error.noTime"));
                return;
            }

            LocalTime hora;

            try {
                hora = LocalTime.parse(horaTexto);
            } catch (Exception ex) {
                mostrarError(t("home.event.error.invalidTime"));
                return;
            }

            try {
                Calendario evento = new Calendario();
                evento.setTitulo(titulo);
                evento.setFecha(fecha);
                evento.setHora(hora);
                evento.setDescripcion(descripcion);

                CalendarioDAO calendarioDAO = new CalendarioDAO();
                boolean creado = calendarioDAO.guardarCalendario(evento, obtenerIdUsuarioActual());

                if (creado) {
                    dialogStage.close();
                    cargarRecordatoriosDiarios();
                    cargarResumenSemanal();
                    mostrarInfo(t("home.event.success.created"));
                } else {
                    mostrarError(t("home.event.error.createFailed"));
                }

            } catch (Exception ex) {
                ex.printStackTrace();
                mostrarError(t("home.event.error.database"));
            }
        });

        buttons.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, subtitle, form, buttons);

        Scene scene = new Scene(root, 560, 460);
        aplicarCssHomeAEscena(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }
    /* =========================================================
       ASIGNATURAS
       ========================================================= */

    private List<AsignaturaHomeOption> cargarAsignaturasParaHome() {
        List<AsignaturaHomeOption> asignaturas = new ArrayList<>();

        String sql = """
            SELECT id, nombre
            FROM asignatura
            WHERE id_usuario = ?
            ORDER BY nombre ASC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, obtenerIdUsuarioActual());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    asignaturas.add(new AsignaturaHomeOption(
                            rs.getInt("id"),
                            rs.getString("nombre")
                    ));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return asignaturas;
    }

    private static class AsignaturaHomeOption {
        private final int id;
        private final String nombre;

        public AsignaturaHomeOption(int id, String nombre) {
            this.id = id;
            this.nombre = nombre == null || nombre.isBlank() ? "Asignatura sin nombre" : nombre;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /* =========================================================
       AUXILIARES TAREAS / EVENTOS
       ========================================================= */

    private boolean esTareaDeHoy(Tarea tarea, LocalDate hoy) {
        if (tarea == null || hoy == null) {
            return false;
        }

        LocalDate fechaTarea = obtenerFechaPrincipalTarea(tarea);
        return fechaTarea != null && fechaTarea.equals(hoy);
    }

    private boolean esTareaDentroDeRango(Tarea tarea, LocalDate inicio, LocalDate fin) {
        LocalDate fecha = obtenerFechaPrincipalTarea(tarea);

        if (fecha == null) {
            return false;
        }

        return !fecha.isBefore(inicio) && !fecha.isAfter(fin);
    }

    private LocalDate obtenerFechaPrincipalTarea(Tarea tarea) {
        if (tarea == null) {
            return null;
        }

        if (tarea.getFechaFinal() != null) {
            return tarea.getFechaFinal().toLocalDate();
        }

        return tarea.getFechaCalendario();
    }

    private boolean esEstadoCompletado(String estado) {
        if (estado == null) {
            return false;
        }

        String estadoNormalizado = estado.trim().toLowerCase(localeES);

        return estadoNormalizado.equals("completada")
                || estadoNormalizado.equals("completado")
                || estadoNormalizado.equals("finalizada")
                || estadoNormalizado.equals("finalizado")
                || estadoNormalizado.equals("hecha")
                || estadoNormalizado.equals("hecho");
    }

    private String obtenerTituloTarea(Tarea tarea) {
        if (tarea == null || tarea.getTipo() == null || tarea.getTipo().isBlank()) {
            return t("home.task.untitled");
        }

        return tarea.getTipo().trim();
    }

    private String obtenerMetaTareaHoy(Tarea tarea) {
        StringBuilder meta = new StringBuilder(t("home.today"));

        if (tarea.getFechaFinal() != null) {
            DateTimeFormatter horaFormatter = DateTimeFormatter.ofPattern("HH:mm");
            meta.append(" · ").append(tarea.getFechaFinal().format(horaFormatter));
        }

        if (tarea.getPrioridad() != null && !tarea.getPrioridad().isBlank()) {
            meta.append(" · ").append(obtenerPrioridadVisible(tarea.getPrioridad()));
        }

        return meta.toString();
    }

    private String obtenerPrioridadVisible(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return t("tasks.priority.medium");
        }

        String prioridadNormalizada = prioridad.trim().toLowerCase(localeES);

        if (prioridadNormalizada.contains("alta")) {
            return t("tasks.priority.high");
        }

        if (prioridadNormalizada.contains("media")) {
            return t("tasks.priority.medium");
        }

        if (prioridadNormalizada.contains("baja")) {
            return t("tasks.priority.low");
        }

        return prioridad.trim();
    }

    private String obtenerEstadoVisible(Tarea tarea) {
        if (tarea.getPrioridad() != null && !tarea.getPrioridad().isBlank()) {
            String prioridad = tarea.getPrioridad().trim().toLowerCase(localeES);

            if (prioridad.contains("alta")) {
                return t("tasks.priority.high");
            }

            if (prioridad.contains("media")) {
                return t("tasks.priority.medium");
            }

            if (prioridad.contains("baja")) {
                return t("tasks.priority.low");
            }
        }

        if (tarea.getEstado() != null && !tarea.getEstado().isBlank()) {
            return tarea.getEstado().trim();
        }

        return t("tasks.status.pending");
    }

    private String obtenerClaseEstadoTarea(Tarea tarea) {
        String prioridad = tarea.getPrioridad() == null ? "" : tarea.getPrioridad().trim().toLowerCase(localeES);
        String estado = tarea.getEstado() == null ? "" : tarea.getEstado().trim().toLowerCase(localeES);

        if (prioridad.contains("alta")) {
            return "reminder-priority-high";
        }

        if (estado.contains("progreso")) {
            return "reminder-priority-progress";
        }

        return "reminder-priority-medium";
    }

    private String obtenerTituloEvento(Calendario evento) {
        if (evento == null || evento.getTitulo() == null || evento.getTitulo().isBlank()) {
            return t("home.event.untitled");
        }

        return evento.getTitulo().trim();
    }

    private String obtenerMetaEvento(Calendario evento) {
        if (evento == null || evento.getHora() == null) {
            return t("home.event.todayNoTime");
        }

        return t("home.today") + " · " + evento.getHora().toString().substring(0, 5);
    }

    private Label crearResumenSemanalLabel(String texto) {
        Label label = new Label(texto);
        label.getStyleClass().add("next-delivery-title");
        label.setWrapText(true);
        return label;
    }

    private String formatearFechaCorta(LocalDate fecha) {
        if (fecha == null) {
            return "sin fecha";
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMM", localeES);
        return fecha.format(formatter);
    }

    private LocalDate obtenerInicioSemana(LocalDate fecha) {
        LocalDate resultado = fecha;

        while (resultado.getDayOfWeek() != DayOfWeek.MONDAY) {
            resultado = resultado.minusDays(1);
        }

        return resultado;
    }

    /* =========================================================
       TARJETAS VISUALES HOME
       ========================================================= */

    private HBox crearRecordatorioItem(String titulo, String meta, String estado, String estadoClass) {
        Label title = new Label(titulo);
        title.getStyleClass().add("daily-reminder-title");
        title.setWrapText(true);

        Label metaLabel = new Label(meta);
        metaLabel.getStyleClass().add("daily-reminder-meta");
        metaLabel.setWrapText(true);

        VBox texts = new VBox(3, title, metaLabel);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Label status = new Label(estado);
        status.getStyleClass().addAll("daily-reminder-status", estadoClass);

        HBox box = new HBox(10, texts, status);
        box.getStyleClass().add("daily-reminder-item");
        box.setAlignment(Pos.CENTER_LEFT);

        return box;
    }

    private void cargarFechaHoy() {
        if (todayDateLabel == null) {
            return;
        }

        LocalDate hoy = LocalDate.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(
                t("home.date.todayPattern"),
                appLocale
        );

        String texto = hoy.format(formatter);

        if (!texto.isBlank()) {
            texto = texto.substring(0, 1).toUpperCase(appLocale) + texto.substring(1);
        }

        todayDateLabel.setText(texto);
    }

    private void cargarMensajesRecientes() {
        if (messagesList == null) {
            return;
        }

        messagesList.getChildren().clear();

        try {
            int idUsuario = obtenerIdUsuarioActual();
            List<MensajeHome> mensajes = chatDAO.obtenerMensajesNoLeidosHome(idUsuario, 3);

            if (messagesCountBadge != null) {
                messagesCountBadge.setText(String.valueOf(mensajes.size()));
            }

            if (messagesCounterLabel != null) {
                if (mensajes.isEmpty()) {
                    messagesCounterLabel.setText(t("home.messages.noUnread"));
                } else if (mensajes.size() == 1) {
                    messagesCounterLabel.setText(t("home.messages.oneUnread"));
                } else {
                    messagesCounterLabel.setText(tf("home.messages.manyUnread", mensajes.size()));
                }
            }

            if (mensajes.isEmpty()) {
                messagesList.getChildren().add(crearMensajeItem(
                        "💬",
                        t("home.messages.none"),
                        t("home.messages.noPending"),
                        ""
                ));
                return;
            }

            for (MensajeHome mensaje : mensajes) {
                messagesList.getChildren().add(crearMensajeItem(
                        obtenerAvatarMensaje(mensaje),
                        mensaje.getTituloSala(),
                        obtenerPreviewMensaje(mensaje),
                        ""
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();

            if (messagesCountBadge != null) {
                messagesCountBadge.setText("0");
            }

            if (messagesCounterLabel != null) {
                messagesCounterLabel.setText(t("home.messages.loadError"));
            }

            messagesList.getChildren().add(crearMensajeItem(
                    "!",
                    t("common.error"),
                    t("home.messages.loadErrorPreview"),
                    ""
            ));
        }
    }
    private int obtenerIdUsuarioActual() {
        Integer idDesdeSessionManager = SessionManager.getUsuarioId();

        if (idDesdeSessionManager != null && idDesdeSessionManager > 0) {
            return idDesdeSessionManager;
        }

        if (Session.getUser() == null) {
            return -1;
        }

        try {
            int idUsuario = Math.toIntExact(Session.getUser().getId());

            SessionManager.iniciarSesion(
                    idUsuario,
                    Session.getUser().getEmail(),
                    Session.getUser().getNombre()
            );

            return idUsuario;

        } catch (Exception e) {
            return -1;
        }
    }
    private String obtenerAvatarMensaje(MensajeHome mensaje) {
        if (mensaje == null || mensaje.getTituloSala() == null || mensaje.getTituloSala().isBlank()) {
            return "💬";
        }

        String titulo = mensaje.getTituloSala().trim();

        if (titulo.length() >= 2) {
            return titulo.substring(0, 2).toUpperCase(localeES);
        }

        return titulo.substring(0, 1).toUpperCase(localeES);
    }

    private String obtenerPreviewMensaje(MensajeHome mensaje) {
        if (mensaje == null) {
            return "";
        }

        String remitente = mensaje.getRemitente() == null || mensaje.getRemitente().isBlank()
                ? "Usuario"
                : mensaje.getRemitente().trim();

        String contenido = mensaje.getContenido() == null || mensaje.getContenido().isBlank()
                ? "Mensaje sin contenido"
                : mensaje.getContenido().trim();

        if (contenido.length() > 52) {
            contenido = contenido.substring(0, 52) + "...";
        }

        return remitente + ": " + contenido;
    }
    private HBox crearMensajeItem(String avatar, String titulo, String preview, String badge) {
        StackPane avatarBox = new StackPane();
        avatarBox.getStyleClass().add("message-avatar");

        Label avatarLabel = new Label(avatar);
        avatarLabel.getStyleClass().add("message-avatar-text");
        avatarBox.getChildren().add(avatarLabel);

        Label title = new Label(titulo);
        title.getStyleClass().add("message-title");

        Label text = new Label(preview);
        text.getStyleClass().add("message-preview");
        text.setWrapText(true);

        VBox messageTexts = new VBox(3, title, text);
        messageTexts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(messageTexts, Priority.ALWAYS);

        HBox box = new HBox(10, avatarBox, messageTexts);
        box.getStyleClass().add("message-item");
        box.setAlignment(Pos.CENTER_LEFT);

        if (badge != null && !badge.isBlank()) {
            Label badgeLabel = new Label(badge);
            badgeLabel.getStyleClass().add("message-small-badge");
            box.getChildren().add(badgeLabel);
        }

        return box;
    }

    private void cargarAsignaturasAccesoRapido() {
        if (resourcesFlow == null) {
            return;
        }

        resourcesFlow.getChildren().clear();

        List<AsignaturaHomeOption> asignaturas = cargarAsignaturasParaHome();

        if (asignaturas.isEmpty()) {
            Label empty = new Label("No hay asignaturas creadas");
            empty.getStyleClass().add("dashboard-card-subtitle");
            empty.setWrapText(true);
            resourcesFlow.getChildren().add(empty);
            return;
        }

        String[] estilos = {
                "quick-chip-blue",
                "quick-chip-orange",
                "quick-chip-cyan",
                "quick-chip-green",
                "quick-chip-pink"
        };

        for (int i = 0; i < asignaturas.size(); i++) {
            AsignaturaHomeOption asignatura = asignaturas.get(i);
            String estilo = estilos[i % estilos.length];

            resourcesFlow.getChildren().add(crearChipAsignatura(asignatura, estilo));
        }
    }

    private Button crearChipAsignatura(AsignaturaHomeOption asignatura, String extraClass) {
        Button button = new Button(asignatura.toString());
        button.getStyleClass().addAll("quick-chip", extraClass);
        button.setOnAction(event -> abrirAsignaturaDesdeHome(asignatura));

        return button;
    }

    private void abrirAsignaturaDesdeHome(AsignaturaHomeOption asignatura) {
        if (asignatura == null) {
            return;
        }

        if (layoutController == null) {
            mostrarError("No se pudo conectar con la navegación principal.");
            return;
        }

        layoutController.goNotesAndOpenSubject(asignatura.getId());
    }

    private void cargarBibliotecaDemo() {
        if (libraryGrid == null) {
            return;
        }

        libraryGrid.getChildren().clear();

        libraryGrid.add(crearBibliotecaTile(
                "📄",
                t("home.library.pdfs"),
                () -> abrirVentanaBiblioteca(
                        t("home.library.pdfs"),
                        bibliotecaService.cargarItemsBiblioteca(TipoBiblioteca.PDFS, obtenerIdUsuarioActual())
                )
        ), 0, 0);

        libraryGrid.add(crearBibliotecaTile(
                "📁",
                t("home.library.documents"),
                () -> abrirVentanaBiblioteca(
                        t("home.library.documents"),
                        bibliotecaService.cargarItemsBiblioteca(TipoBiblioteca.DOCUMENTOS, obtenerIdUsuarioActual())
                )
        ), 1, 0);

        libraryGrid.add(crearBibliotecaTile(
                "📝",
                t("home.library.notes"),
                () -> abrirVentanaBiblioteca(
                        t("home.library.notes"),
                        bibliotecaService.cargarItemsBiblioteca(TipoBiblioteca.APUNTES, obtenerIdUsuarioActual())
                )
        ), 0, 1);

        libraryGrid.add(crearBibliotecaTile(
                "⭐",
                t("home.library.recent"),
                () -> abrirVentanaBiblioteca(
                        t("home.library.recent"),
                        bibliotecaService.cargarItemsBiblioteca(TipoBiblioteca.RECIENTES, obtenerIdUsuarioActual())
                )
        ), 1, 1);
    }
    private VBox crearBibliotecaTile(String icono, String texto, Runnable accion) {
        Label icon = new Label(icono);
        icon.getStyleClass().add("library-icon");

        Label label = new Label(texto);
        label.getStyleClass().add("library-label");
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);

        VBox box = new VBox(8, icon, label);
        box.getStyleClass().add("library-tile");
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setCursor(Cursor.HAND);

        box.setOnMouseClicked(event -> {
            if (accion != null) {
                accion.run();
            }
        });

        GridPane.setHgrow(box, Priority.ALWAYS);
        GridPane.setVgrow(box, Priority.ALWAYS);

        return box;
    }

    /* =========================================================
   BIBLIOTECA DIGITAL - VENTANA Y ACCIONES
   ========================================================= */

    private void abrirVentanaBiblioteca(String tituloVentana, List<BibliotecaItem> items) {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);

        if (libraryGrid != null && libraryGrid.getScene() != null) {
            dialogStage.initOwner(libraryGrid.getScene().getWindow());
        }

        dialogStage.setTitle(tituloVentana);
        dialogStage.setResizable(true);

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("home-modal-root");

        Label title = new Label(tituloVentana);
        title.getStyleClass().add("home-modal-title");

        Label subtitle = new Label("Materiales guardados en tus asignaturas.");
        subtitle.getStyleClass().add("home-modal-subtitle");
        subtitle.setWrapText(true);

        VBox listBox = new VBox(10);
        listBox.getStyleClass().add("library-list-box");

        if (items == null || items.isEmpty()) {
            Label empty = new Label("No hay materiales disponibles en esta sección.");
            empty.getStyleClass().add("home-modal-subtitle");
            empty.setWrapText(true);
            listBox.getChildren().add(empty);
        } else {
            for (BibliotecaItem item : items) {
                listBox.getChildren().add(crearBibliotecaItemRow(item));
            }
        }

        ScrollPane scrollPane = new ScrollPane(listBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.getStyleClass().add("library-modal-scroll");

        Button cerrarBtn = new Button("Cerrar");
        cerrarBtn.getStyleClass().add("home-modal-secondary-button");
        cerrarBtn.setOnAction(event -> dialogStage.close());

        HBox buttons = new HBox(10, cerrarBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, subtitle, scrollPane, buttons);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Scene scene = new Scene(root, 620, 520);
        aplicarCssHomeAEscena(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }

    private HBox crearBibliotecaItemRow(BibliotecaItem item) {
        Label icon = new Label(obtenerIconoBiblioteca(item));
        icon.getStyleClass().add("library-row-icon");

        Label title = new Label(item.getNombre());
        title.getStyleClass().add("library-row-title");
        title.setWrapText(true);

        Label meta = new Label(
                item.getAsignatura()
                        + " · "
                        + item.getTipo()
                        + " · "
                        + formatearFechaArchivo(item.getUltimaModificacion())
        );
        meta.getStyleClass().add("library-row-meta");
        meta.setWrapText(true);

        VBox texts = new VBox(4, title, meta);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox row = new HBox(12, icon, texts);
        row.getStyleClass().add("library-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setCursor(Cursor.HAND);

        row.setOnMouseClicked(event -> abrirArchivoBiblioteca(item.getArchivo()));

        return row;
    }

    private String obtenerIconoBiblioteca(BibliotecaItem item) {
        if (item == null || item.getTipo() == null) {
            return "📄";
        }

        String tipo = item.getTipo().trim().toLowerCase(localeES);

        if (tipo.equals("pdf")) {
            return "📄";
        }

        if (tipo.equals("apunte")) {
            return "📝";
        }

        if (tipo.equals("txt")) {
            return "📃";
        }

        if (tipo.equals("doc") || tipo.equals("docx")) {
            return "📘";
        }

        if (tipo.equals("ppt") || tipo.equals("pptx")) {
            return "📊";
        }

        return "📁";
    }

    private String formatearFechaArchivo(long timestamp) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", localeES);

            return Instant.ofEpochMilli(timestamp)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                    .format(formatter);

        } catch (Exception e) {
            return "sin fecha";
        }
    }

    private void abrirArchivoBiblioteca(File archivo) {
        try {
            if (archivo == null || !archivo.exists()) {
                mostrarError("No se encontró el archivo.");
                return;
            }

            if (!Desktop.isDesktopSupported()) {
                mostrarError("Tu sistema no permite abrir archivos automáticamente.");
                return;
            }

            Desktop.getDesktop().open(archivo);

        } catch (IOException e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir el archivo.");
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("Ocurrió un error al abrir el material.");
        }
    }

    private void cargarSpotify() {
        if (spotifyWebView == null) {
            return;
        }

        try {
            WebEngine engine = spotifyWebView.getEngine();

            engine.loadContent("""
                    <html>
                    <body style="margin:0;padding:0;background:transparent;overflow:hidden;">
                      <iframe style="border-radius:12px"
                        src="https://open.spotify.com/embed/playlist/37i9dQZF1DX8NTLI2TtZa6?utm_source=generator"
                        width="100%"
                        height="88"
                        frameborder="0"
                        allowfullscreen=""
                        allow="autoplay; clipboard-write; encrypted-media; fullscreen; picture-in-picture"
                        loading="lazy">
                      </iframe>
                    </body>
                    </html>
                    """);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* =========================================================
       AUXILIARES HORARIO
       ========================================================= */

    private boolean esFormatoBloqueValido(String bloque) {
        if (bloque == null || !bloque.matches("^\\d{2}:\\d{2} - \\d{2}:\\d{2}$")) {
            return false;
        }

        try {
            String[] partes = bloque.split(" - ");
            LocalTime.parse(partes[0].trim());
            LocalTime.parse(partes[1].trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String convertirColumnaADia(int col) {
        return switch (col) {
            case 1 -> "Lunes";
            case 2 -> "Martes";
            case 3 -> "Miercoles";
            case 4 -> "Jueves";
            case 5 -> "Viernes";
            case 6 -> "Sabado";
            case 7 -> "Domingo";
            default -> "";
        };
    }

    private int convertirDiaAColumna(String diaSemana) {
        if (diaSemana == null) {
            return -1;
        }

        return switch (diaSemana) {
            case "Lunes" -> 1;
            case "Martes" -> 2;
            case "Miercoles" -> 3;
            case "Jueves" -> 4;
            case "Viernes" -> 5;
            case "Sabado" -> 6;
            case "Domingo" -> 7;
            default -> -1;
        };
    }

    private int convertirTramoAFila(LocalTime horaInicio, LocalTime horaFin) {
        if (horaInicio == null || horaFin == null) {
            return -1;
        }

        String tramoBuscado = formatearHora(horaInicio) + " - " + formatearHora(horaFin);

        for (int i = 0; i < hours.size(); i++) {
            if (hours.get(i).equals(tramoBuscado)) {
                return i + 1;
            }
        }

        return -1;
    }

    private String obtenerHoraInicioDesdeFila(int row) {
        if (row < 1 || row > hours.size()) {
            return "08:00";
        }

        String bloque = hours.get(row - 1);
        return bloque.split(" - ")[0].trim();
    }

    private String obtenerHoraFinDesdeFila(int row) {
        if (row < 1 || row > hours.size()) {
            return "09:00";
        }

        String bloque = hours.get(row - 1);
        return bloque.split(" - ")[1].trim();
    }

    private Label makeCell(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private void aplicarTamanoCelda(javafx.scene.Node node, double width, double height) {
        if (node instanceof javafx.scene.layout.Region region) {
            region.setMinWidth(width);
            region.setPrefWidth(width);
            region.setMaxWidth(width);

            region.setMinHeight(height);
            region.setPrefHeight(height);
            region.setMaxHeight(height);
        }
    }

    private String formatearHora(LocalTime hora) {
        return String.format("%02d:%02d", hora.getHour(), hora.getMinute());
    }

    private String capitalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }

        String limpio = texto.trim().toLowerCase(localeES);
        return limpio.substring(0, 1).toUpperCase(localeES) + limpio.substring(1);
    }

    /* =========================================================
       ACCIONES
       ========================================================= */

    @FXML
    private void onOpenMessages() {
        if (layoutController == null) {
            mostrarError("No se pudo conectar con la navegación principal.");
            return;
        }

        layoutController.goRoomsFromHome();
    }

    @FXML
    private void onCreateTask() {
        abrirFormularioTareaRapida();
    }

    @FXML
    private void onCreateEvent() {
        abrirFormularioEventoRapido();
    }

    /* =========================================================
       DIÁLOGOS
       ========================================================= */

    private void aplicarCssHomeAEscena(Scene scene) {
        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/home.css")
                    .toExternalForm();

            scene.getStylesheets().add(css);

            if (scheduleGrid != null && scheduleGrid.getScene() != null) {
                scene.getRoot().getStyleClass().addAll(
                        scheduleGrid.getScene().getRoot().getStyleClass()
                );
            }

        } catch (Exception ignored) {
        }
    }

    private void aplicarEstiloDialog(TextInputDialog dialog) {
        aplicarEstiloDialogBase(dialog);
    }

    private void aplicarEstiloDialog(Dialog<?> dialog) {
        aplicarEstiloDialogBase(dialog);
    }


    private void aplicarEstiloDialogBase(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/home.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception ignored) {
        }

        dialog.setGraphic(null);
        pane.setGraphic(null);

        if (!pane.getStyleClass().contains("dialog-pane-custom")) {
            pane.getStyleClass().add("dialog-pane-custom");
        }

        if (scheduleGrid != null && scheduleGrid.getScene() != null) {
            pane.getStyleClass().addAll(
                    scheduleGrid.getScene().getRoot().getStyleClass()
            );
        }

        Button okButton = (Button) pane.lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setText(t("common.accept"));
        }

        Button cancelButton = (Button) pane.lookupButton(ButtonType.CANCEL);
        if (cancelButton != null) {
            cancelButton.setText(t("common.cancel"));
        }
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Información");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);

        aplicarEstiloDialog(alert);
        alert.showAndWait();
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("No se pudo guardar");
        alert.setContentText(mensaje);

        aplicarEstiloDialog(alert);
        alert.showAndWait();
    }

    private String t(String key) {
        return bundle.getString(key);
    }

    private String tf(String key, Object... args) {
        return MessageFormat.format(bundle.getString(key), args);
    }
}