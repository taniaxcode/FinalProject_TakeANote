package com.example.takeanote.controller.calendario;

import com.example.takeanote.dao.calendario.CalendarioDAO;
import com.example.takeanote.model.calendario.Calendario;
import com.example.takeanote.model.login.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.example.takeanote.theme.LanguageManager;

import java.text.MessageFormat;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class CalendarController {

    /* =========================================================
       FXML
       ========================================================= */

    @FXML private BorderPane rootPane;

    @FXML private Label monthLabel;

    @FXML private GridPane weekHeader;
    @FXML private GridPane calendarGrid;

    @FXML private VBox monthView;

    @FXML private Button viewToggleBtn;

    @FXML private ScrollPane agendaScroll;
    @FXML private VBox agendaList;
    @FXML private Button todayBtn;
    private ResourceBundle bundle;
    private Locale appLocale;

    /* =========================================================
       CONFIGURACIÓN
       ========================================================= */

    private Locale localeES = Locale.of("es", "ES");

    private String[] obtenerDiasSemana() {
        return new String[]{
                t("calendar.day.monday"),
                t("calendar.day.tuesday"),
                t("calendar.day.wednesday"),
                t("calendar.day.thursday"),
                t("calendar.day.friday"),
                t("calendar.day.saturday"),
                t("calendar.day.sunday")
        };
    }

    private YearMonth currentYearMonth;
    private LocalDate today;

    private boolean agendaMode = false;

    /* =========================================================
       INICIALIZACIÓN
       ========================================================= */

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );

        appLocale = LanguageManager.getLocale();
        localeES = appLocale;

        today = LocalDate.now();
        currentYearMonth = YearMonth.now();

        traducirTextosFijos();

        buildWeekHeader();
        showCalendarMode();
        refreshView();
    }

    private void traducirTextosFijos() {
        if (todayBtn != null) {
            todayBtn.setText(t("calendar.today"));
        }

        if (viewToggleBtn != null) {
            viewToggleBtn.setText(t("calendar.view.agenda"));
        }
    }

    private Integer getIdUsuarioActual() {
        if (!SessionManager.haySesionActiva() || SessionManager.getUsuarioId() == null) {
            System.err.println("No hay sesión activa en CalendarController.");
            return null;
        }

        return SessionManager.getUsuarioId();
    }

    /* =========================================================
       ACCIONES CABECERA
       ========================================================= */

    @FXML
    private void prevMonth() {
        currentYearMonth = currentYearMonth.minusMonths(1);
        refreshView();
    }

    @FXML
    private void nextMonth() {
        currentYearMonth = currentYearMonth.plusMonths(1);
        refreshView();
    }

    @FXML
    private void goToday() {
        today = LocalDate.now();
        currentYearMonth = YearMonth.now();
        refreshView();
    }

    @FXML
    private void toggleCalendarView() {
        agendaMode = !agendaMode;

        if (agendaMode) {
            showAgendaMode();
        } else {
            showCalendarMode();
        }

        refreshView();
    }

    /* =========================================================
       CAMBIO DE VISTA
       ========================================================= */

    private void refreshView() {
        updateMonthLabel();

        if (agendaMode) {
            buildAgenda();
        } else {
            buildCalendar();
        }
    }

    private void showCalendarMode() {
        if (monthView != null) {
            monthView.setVisible(true);
            monthView.setManaged(true);
        }

        if (agendaScroll != null) {
            agendaScroll.setVisible(false);
            agendaScroll.setManaged(false);
        }

        if (viewToggleBtn != null) {
            viewToggleBtn.setText(t("calendar.view.agenda"));
        }
    }

    private void showAgendaMode() {
        if (monthView != null) {
            monthView.setVisible(false);
            monthView.setManaged(false);
        }

        if (agendaScroll != null) {
            agendaScroll.setVisible(true);
            agendaScroll.setManaged(true);
        }

        if (viewToggleBtn != null) {
            viewToggleBtn.setText(t("calendar.view.calendar"));
        }
    }

    private void updateMonthLabel() {
        String mesTexto = currentYearMonth.getMonth().getDisplayName(TextStyle.FULL, appLocale);
        mesTexto = capitalizar(mesTexto);

        monthLabel.setText(mesTexto + " " + currentYearMonth.getYear());
    }

    /* =========================================================
       CABECERA DE DÍAS
       ========================================================= */

    private void buildWeekHeader() {
        if (weekHeader == null) {
            return;
        }

        weekHeader.getChildren().clear();
        weekHeader.getColumnConstraints().clear();

        String[] diasSemana = obtenerDiasSemana();

        for (int i = 0; i < 7; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            cc.setHalignment(HPos.CENTER);

            weekHeader.getColumnConstraints().add(cc);

            Label dayLabel = new Label(diasSemana[i]);
            dayLabel.getStyleClass().add("calendar-weekday");
            dayLabel.setMaxWidth(Double.MAX_VALUE);
            dayLabel.setAlignment(Pos.CENTER);

            weekHeader.add(dayLabel, i, 0);
        }
    }

    /* =========================================================
       VISTA CALENDARIO MENSUAL
       ========================================================= */

    private void buildCalendar() {
        if (calendarGrid == null) {
            return;
        }

        calendarGrid.getChildren().clear();
        calendarGrid.getColumnConstraints().clear();
        calendarGrid.getRowConstraints().clear();

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return;
        }

        for (int i = 0; i < 7; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            cc.setHalignment(HPos.CENTER);

            calendarGrid.getColumnConstraints().add(cc);
        }

        for (int i = 0; i < 6; i++) {
            RowConstraints rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS);
            rc.setPercentHeight(100.0 / 6.0);

            calendarGrid.getRowConstraints().add(rc);
        }

        LocalDate primerDiaMes = currentYearMonth.atDay(1);
        LocalDate ultimoDiaMes = currentYearMonth.atEndOfMonth();

        CalendarioDAO dao = new CalendarioDAO();
        Map<LocalDate, List<Calendario>> eventosPorFecha =
                dao.obtenerEventosEntreFechas(primerDiaMes, ultimoDiaMes, idUsuarioActual);

        int diasEnMes = currentYearMonth.lengthOfMonth();
        int primeraColumna = primerDiaMes.getDayOfWeek().getValue() - 1;

        int dia = 1;

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {

                VBox cell = crearCeldaCalendario();

                if (row == 0 && col < primeraColumna) {
                    cell.getStyleClass().add("calendar-cell-empty");

                } else if (dia > diasEnMes) {
                    cell.getStyleClass().add("calendar-cell-empty");

                } else {
                    LocalDate fechaCelda = currentYearMonth.atDay(dia);

                    rellenarCeldaConDia(cell, fechaCelda, dia, eventosPorFecha);

                    dia++;
                }

                GridPane.setHgrow(cell, Priority.ALWAYS);
                GridPane.setVgrow(cell, Priority.ALWAYS);

                calendarGrid.add(cell, col, row);
            }
        }
    }

    private VBox crearCeldaCalendario() {
        VBox cell = new VBox();
        cell.setAlignment(Pos.TOP_LEFT);
        cell.setFillWidth(true);
        cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        cell.setSpacing(6);
        cell.getStyleClass().add("calendar-cell");

        return cell;
    }

    private void rellenarCeldaConDia(
            VBox cell,
            LocalDate fechaCelda,
            int dia,
            Map<LocalDate, List<Calendario>> eventosPorFecha
    ) {
        Label dayNumber = new Label(String.valueOf(dia));
        dayNumber.getStyleClass().add("calendar-day-number");

        if (fechaCelda.equals(today)) {
            dayNumber.getStyleClass().add("calendar-day-today");
            cell.getStyleClass().add("calendar-cell-today");
        }

        cell.getChildren().add(dayNumber);

        List<Calendario> eventosDia = eventosPorFecha.get(fechaCelda);

        if (eventosDia != null && !eventosDia.isEmpty()) {
            int maxMostrar = 2;

            for (int i = 0; i < Math.min(eventosDia.size(), maxMostrar); i++) {
                Calendario evento = eventosDia.get(i);

                Label eventoLabel = new Label(construirTextoEvento(evento));
                eventoLabel.getStyleClass().add("calendar-event");
                eventoLabel.setWrapText(true);

                cell.getChildren().add(eventoLabel);
            }

            if (eventosDia.size() > maxMostrar) {
                Label masLabel = new Label(tf("calendar.moreEvents", eventosDia.size() - maxMostrar));
                masLabel.getStyleClass().add("calendar-more-events-label");
                cell.getChildren().add(masLabel);
            }
        }

        cell.setOnMouseClicked(event -> {
            List<Calendario> eventosDelDia = eventosPorFecha.get(fechaCelda);

            if (eventosDelDia == null || eventosDelDia.isEmpty()) {
                abrirDialogoEvento(fechaCelda, null);
            } else {
                mostrarMenuDiaConEventos(cell, fechaCelda, eventosDelDia);
            }
        });
    }

    /* =========================================================
       VISTA AGENDA
       ========================================================= */

    private void buildAgenda() {
        if (agendaList == null) {
            return;
        }

        agendaList.getChildren().clear();

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            agendaList.getChildren().add(createEmptyAgendaCard());
            return;
        }

        LocalDate primerDiaMes = currentYearMonth.atDay(1);
        LocalDate ultimoDiaMes = currentYearMonth.atEndOfMonth();

        CalendarioDAO dao = new CalendarioDAO();
        Map<LocalDate, List<Calendario>> eventosPorFecha =
                dao.obtenerEventosEntreFechas(primerDiaMes, ultimoDiaMes, idUsuarioActual);

        boolean hayEventos = false;

        for (LocalDate fecha = primerDiaMes; !fecha.isAfter(ultimoDiaMes); fecha = fecha.plusDays(1)) {
            List<Calendario> eventosDia = eventosPorFecha.get(fecha);

            if (eventosDia == null || eventosDia.isEmpty()) {
                continue;
            }

            hayEventos = true;
            agendaList.getChildren().add(createAgendaDayBlock(fecha, eventosDia));
        }

        if (!hayEventos) {
            agendaList.getChildren().add(createEmptyAgendaCard());
        }
    }

    private VBox createAgendaDayBlock(LocalDate fecha, List<Calendario> eventos) {
        VBox block = new VBox(10);
        block.getStyleClass().add("calendar-agenda-day-block");

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label dayNumber = new Label(String.valueOf(fecha.getDayOfMonth()));
        dayNumber.getStyleClass().add("calendar-agenda-day-number");

        String dayNameText = fecha.getDayOfWeek().getDisplayName(TextStyle.FULL, appLocale);
        String monthText = fecha.getMonth().getDisplayName(TextStyle.FULL, appLocale);

        Label dayName = new Label(
                tf("calendar.agenda.dayTitle",
                        capitalizar(dayNameText),
                        fecha.getDayOfMonth(),
                        monthText
                )
        );
        dayName.getStyleClass().add("calendar-agenda-day-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button menuBtn = new Button("⋮");
        menuBtn.getStyleClass().setAll("calendar-agenda-menu-btn");
        menuBtn.setFocusTraversable(false);
        menuBtn.setOnAction(e -> mostrarMenuAgendaEvento(menuBtn, eventos));

        header.getChildren().addAll(dayNumber, dayName, spacer, menuBtn);

        VBox eventsBox = new VBox(8);
        eventsBox.getStyleClass().add("calendar-agenda-events-box");

        for (Calendario evento : eventos) {
            eventsBox.getChildren().add(createAgendaEventItem(evento));
        }

        block.getChildren().addAll(header, eventsBox);

        return block;
    }

    private HBox createAgendaEventItem(Calendario evento) {
        HBox item = new HBox(12);
        item.setAlignment(Pos.CENTER_LEFT);
        item.getStyleClass().add("calendar-agenda-event-item");

        Label time = new Label(
                evento.getHora() == null ? "--:--" : evento.getHora().toString().substring(0, 5)
        );
        time.getStyleClass().add("calendar-agenda-event-time");

        VBox texts = new VBox(3);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Label title = new Label(
                evento.getTitulo() == null || evento.getTitulo().isBlank()
                        ? t("calendar.event.untitled")
                        : evento.getTitulo()
        );
        title.getStyleClass().add("calendar-agenda-event-title");
        title.setWrapText(true);

        Label description = new Label(
                evento.getDescripcion() == null || evento.getDescripcion().isBlank()
                        ? t("calendar.event.noDescription")
                        : evento.getDescripcion()
        );
        description.getStyleClass().add("calendar-agenda-event-description");
        description.setWrapText(true);

        texts.getChildren().addAll(title, description);
        item.getChildren().addAll(time, texts);

        item.setOnMouseClicked(e -> abrirDialogoEvento(evento.getFecha(), evento));

        return item;
    }

    private VBox createEmptyAgendaCard() {
        VBox empty = new VBox(12);
        empty.setAlignment(Pos.CENTER);
        empty.getStyleClass().add("calendar-agenda-empty-card");

        Label icon = new Label("📅");
        icon.getStyleClass().add("calendar-agenda-empty-icon");

        Label title = new Label(t("calendar.agenda.emptyTitle"));
        title.getStyleClass().add("calendar-agenda-empty-title");

        Label subtitle = new Label(t("calendar.agenda.emptySubtitle"));
        subtitle.getStyleClass().add("calendar-agenda-empty-subtitle");
        subtitle.setWrapText(true);

        Button createBtn = new Button(t("calendar.agenda.createToday"));
        createBtn.getStyleClass().add("calendar-agenda-empty-button");
        createBtn.setOnAction(e -> abrirDialogoEvento(LocalDate.now(), null));

        empty.getChildren().addAll(icon, title, subtitle, createBtn);

        return empty;
    }

    /* =========================================================
       MENÚS CONTEXTUALES
       ========================================================= */

    private void mostrarMenuDiaConEventos(Node anchor, LocalDate fecha, List<Calendario> eventosDelDia) {
        ContextMenu menu = crearMenuBase();

        MenuItem agregarItem = new MenuItem(t("calendar.menu.addEvent"));
        agregarItem.setOnAction(e -> abrirDialogoEvento(fecha, null));

        Menu editarMenu = new Menu(t("common.edit"));
        Menu eliminarMenu = new Menu(t("common.delete"));

        for (Calendario evento : eventosDelDia) {
            String texto = construirTextoEvento(evento);

            MenuItem editarItem = new MenuItem(texto);
            editarItem.setOnAction(e -> abrirDialogoEvento(fecha, evento));

            MenuItem eliminarItem = new MenuItem(texto);
            eliminarItem.setOnAction(e -> confirmarEliminarEvento(evento));

            editarMenu.getItems().add(editarItem);
            eliminarMenu.getItems().add(eliminarItem);
        }

        menu.getItems().addAll(
                agregarItem,
                new SeparatorMenuItem(),
                editarMenu,
                eliminarMenu
        );

        menu.show(anchor, javafx.geometry.Side.BOTTOM, 0, 4);
    }

    private void mostrarMenuAgendaEvento(Node anchor, List<Calendario> eventosDelDia) {
        ContextMenu menu = crearMenuBase();

        Menu editarMenu = new Menu(t("common.edit"));
        Menu eliminarMenu = new Menu(t("common.delete"));

        for (Calendario evento : eventosDelDia) {
            String texto = construirTextoEvento(evento);

            MenuItem editarItem = new MenuItem(texto);
            editarItem.setOnAction(e -> abrirDialogoEvento(evento.getFecha(), evento));

            MenuItem eliminarItem = new MenuItem(texto);
            eliminarItem.setOnAction(e -> confirmarEliminarEvento(evento));

            editarMenu.getItems().add(editarItem);
            eliminarMenu.getItems().add(eliminarItem);
        }

        menu.getItems().addAll(editarMenu, eliminarMenu);
        menu.show(anchor, javafx.geometry.Side.BOTTOM, 0, 4);
    }

    private ContextMenu crearMenuBase() {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("calendar-context-menu");
        return menu;
    }

    /* =========================================================
       FORMULARIO CREAR / EDITAR EVENTO
       ========================================================= */

    private void abrirDialogoEvento(LocalDate fechaSeleccionada, Calendario eventoEditar) {
        boolean modoEdicion = eventoEditar != null;

        Stage dialogStage = new Stage();
        dialogStage.initOwner(rootPane.getScene().getWindow());
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setTitle(modoEdicion ? t("calendar.dialog.editTitle") : t("calendar.dialog.newTitle"));
        dialogStage.setResizable(false);

        VBox root = new VBox(18);
        root.getStyleClass().add("custom-modal-root");
        root.setPadding(new Insets(22));

        Label title = new Label(modoEdicion ? t("calendar.dialog.editEvent") : t("calendar.dialog.createEvent"));
        title.getStyleClass().add("custom-modal-title");

        Label subtitle = new Label(
                modoEdicion
                        ? tf("calendar.dialog.editSubtitle", formatearFechaLarga(fechaSeleccionada))
                        : tf("calendar.dialog.createSubtitle", formatearFechaLarga(fechaSeleccionada))
        );
        subtitle.getStyleClass().add("custom-modal-subtitle");
        subtitle.setWrapText(true);

        GridPane form = crearFormularioEvento(fechaSeleccionada, eventoEditar, modoEdicion, dialogStage);

        root.getChildren().addAll(title, subtitle, form);

        Scene scene = new Scene(root, 620, 430);
        aplicarEstilosAlStage(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }

    private GridPane crearFormularioEvento(
            LocalDate fechaSeleccionada,
            Calendario eventoEditar,
            boolean modoEdicion,
            Stage dialogStage
    ) {
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);

        ColumnConstraints c1 = new ColumnConstraints();
        c1.setMinWidth(95);

        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        c2.setFillWidth(true);

        form.getColumnConstraints().addAll(c1, c2);

        Label tituloLbl = crearLabelFormulario(t("common.title"));
        Label fechaLbl = crearLabelFormulario(t("common.date"));
        Label horaLbl = crearLabelFormulario(t("common.time"));
        Label descLbl = crearLabelFormulario(t("common.description"));

        TextField tituloField = new TextField();
        tituloField.setPromptText(t("common.title"));
        tituloField.getStyleClass().add("custom-modal-field");

        Label fechaValor = new Label(formatearFechaLarga(fechaSeleccionada));
        fechaValor.getStyleClass().add("custom-modal-subtitle");

        ComboBox<String> horaCombo = crearComboHoras();

        TextArea descripcionArea = new TextArea();
        descripcionArea.setPromptText(t("common.description"));
        descripcionArea.setPrefRowCount(4);
        descripcionArea.setWrapText(true);
        descripcionArea.getStyleClass().addAll("custom-modal-field", "custom-modal-area");

        if (modoEdicion) {
            cargarDatosEventoEnFormulario(eventoEditar, tituloField, horaCombo, descripcionArea);
        } else {
            horaCombo.setValue("08:00");
        }

        HBox buttons = crearBotonesFormulario(
                fechaSeleccionada,
                eventoEditar,
                modoEdicion,
                dialogStage,
                tituloField,
                horaCombo,
                descripcionArea
        );

        form.add(tituloLbl, 0, 0);
        form.add(tituloField, 1, 0);

        form.add(fechaLbl, 0, 1);
        form.add(fechaValor, 1, 1);

        form.add(horaLbl, 0, 2);
        form.add(horaCombo, 1, 2);

        form.add(descLbl, 0, 3);
        form.add(descripcionArea, 1, 3);

        form.add(buttons, 1, 4);

        return form;
    }

    private Label crearLabelFormulario(String texto) {
        Label label = new Label(texto);
        label.getStyleClass().add("custom-modal-label");
        return label;
    }

    private ComboBox<String> crearComboHoras() {
        ComboBox<String> horaCombo = new ComboBox<>();

        horaCombo.getItems().addAll(
                "08:00", "09:00", "10:00", "11:00",
                "12:00", "13:00", "14:00", "15:00",
                "16:00", "17:00", "18:00", "19:00",
                "20:00", "21:00"
        );

        horaCombo.getStyleClass().addAll("custom-modal-field", "custom-modal-combo");
        horaCombo.setMaxWidth(Double.MAX_VALUE);

        return horaCombo;
    }

    private void cargarDatosEventoEnFormulario(
            Calendario eventoEditar,
            TextField tituloField,
            ComboBox<String> horaCombo,
            TextArea descripcionArea
    ) {
        if (eventoEditar == null) {
            return;
        }

        tituloField.setText(eventoEditar.getTitulo());

        if (eventoEditar.getHora() != null) {
            horaCombo.setValue(eventoEditar.getHora().toString().substring(0, 5));
        } else {
            horaCombo.setValue("08:00");
        }

        descripcionArea.setText(eventoEditar.getDescripcion());
    }

    private HBox crearBotonesFormulario(
            LocalDate fechaSeleccionada,
            Calendario eventoEditar,
            boolean modoEdicion,
            Stage dialogStage,
            TextField tituloField,
            ComboBox<String> horaCombo,
            TextArea descripcionArea
    ) {
        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button(t("common.cancel"));
        cancelBtn.getStyleClass().add("custom-modal-secondary-button");
        cancelBtn.setOnAction(ev -> dialogStage.close());

        Button saveBtn = new Button(modoEdicion ? t("common.update") : t("common.save"));
        saveBtn.getStyleClass().add("custom-modal-primary-button");
        saveBtn.setDisable(tituloField.getText() == null || tituloField.getText().trim().isEmpty());

        tituloField.textProperty().addListener((obs, oldVal, newVal) ->
                saveBtn.setDisable(newVal == null || newVal.trim().isEmpty())
        );

        saveBtn.setOnAction(ev -> guardarEventoDesdeFormulario(
                fechaSeleccionada,
                eventoEditar,
                modoEdicion,
                dialogStage,
                tituloField,
                horaCombo,
                descripcionArea
        ));

        buttons.getChildren().addAll(cancelBtn, saveBtn);

        return buttons;
    }

    private void guardarEventoDesdeFormulario(
            LocalDate fechaSeleccionada,
            Calendario eventoEditar,
            boolean modoEdicion,
            Stage dialogStage,
            TextField tituloField,
            ComboBox<String> horaCombo,
            TextArea descripcionArea
    ) {
        String titulo = tituloField.getText() != null ? tituloField.getText().trim() : "";
        String horaTexto = horaCombo.getValue();
        String descripcion = descripcionArea.getText() != null ? descripcionArea.getText().trim() : "";

        if (titulo.isBlank()) {
            mostrarAlerta(t("common.error"), t("calendar.error.emptyTitle"));
            return;
        }

        if (horaTexto == null || horaTexto.isBlank()) {
            mostrarAlerta(t("common.error"), t("calendar.error.noTime"));
            return;
        }

        LocalTime hora;

        try {
            hora = LocalTime.parse(horaTexto);
        } catch (Exception e) {
            mostrarAlerta(t("common.error"), t("calendar.error.invalidTime"));
            return;
        }

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            mostrarAlerta(t("common.error"), t("calendar.error.noSession"));
            return;
        }

        CalendarioDAO dao = new CalendarioDAO();
        boolean ok;

        if (modoEdicion) {
            eventoEditar.setTitulo(titulo);
            eventoEditar.setFecha(fechaSeleccionada);
            eventoEditar.setHora(hora);
            eventoEditar.setDescripcion(descripcion);

            ok = dao.actualizarCalendario(eventoEditar, idUsuarioActual);
        } else {
            Calendario calendario = new Calendario();
            calendario.setTitulo(titulo);
            calendario.setFecha(fechaSeleccionada);
            calendario.setHora(hora);
            calendario.setDescripcion(descripcion);

            ok = dao.guardarCalendario(calendario, idUsuarioActual);
        }

        if (ok) {
            dialogStage.close();

            mostrarAlerta(
                    t("common.success"),
                    modoEdicion ? t("calendar.success.updated") : t("calendar.success.saved")
            );

            refreshView();

        } else {
            mostrarAlerta(
                    t("common.error"),
                    modoEdicion ? t("calendar.error.updateFailed") : t("calendar.error.saveFailed")
            );
        }
    }

    /* =========================================================
       ELIMINAR EVENTO
       ========================================================= */

    private void confirmarEliminarEvento(Calendario evento) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(t("calendar.delete.title"));
        alert.setHeaderText(t("calendar.delete.header"));
        alert.setContentText(construirTextoEvento(evento));
        alert.setGraphic(null);

        ButtonType cancelarBtn = new ButtonType(t("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType eliminarBtn = new ButtonType(t("common.delete"), ButtonBar.ButtonData.OK_DONE);

        alert.getButtonTypes().setAll(cancelarBtn, eliminarBtn);

        aplicarEstilosAlAlert(alert);

        DialogPane pane = alert.getDialogPane();

        Button eliminarButton = (Button) pane.lookupButton(eliminarBtn);
        Button cancelarButton = (Button) pane.lookupButton(cancelarBtn);

        if (eliminarButton != null) {
            eliminarButton.getStyleClass().add("calendar-alert-danger-button");
        }

        if (cancelarButton != null) {
            cancelarButton.getStyleClass().add("calendar-alert-cancel-button");
        }

        alert.showAndWait().ifPresent(response -> {
            if (response == eliminarBtn) {
                Integer idUsuarioActual = getIdUsuarioActual();

                if (idUsuarioActual == null) {
                    mostrarAlerta(t("common.error"), t("calendar.error.noSession"));
                    return;
                }

                CalendarioDAO dao = new CalendarioDAO();
                boolean eliminado = dao.eliminarCalendario(evento.getId(), idUsuarioActual);

                if (eliminado) {
                    mostrarAlerta(t("common.success"), t("calendar.success.deleted"));
                    refreshView();
                } else {
                    mostrarAlerta(t("common.error"), t("calendar.error.deleteFailed"));
                }
            }
        });
    }

    /* =========================================================
       ALERTAS
       ========================================================= */

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType(t("common.accept"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstilosAlAlert(alert);

        alert.showAndWait();
    }
    private void aplicarEstilosAlAlert(Alert alert) {
        DialogPane pane = alert.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/calen.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!pane.getStyleClass().contains("calendar-alert-dialog")) {
            pane.getStyleClass().add("calendar-alert-dialog");
        }

        if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getRoot() != null) {
            pane.getStyleClass().addAll(rootPane.getStyleClass());

            for (String styleClass : rootPane.getScene().getRoot().getStyleClass()) {
                if (styleClass.startsWith("theme-") && !pane.getStyleClass().contains(styleClass)) {
                    pane.getStyleClass().add(styleClass);
                }
            }
        }
    }
    private void aplicarEstilosAlStage(Scene scene) {
        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/calen.css")
                    .toExternalForm();

            scene.getStylesheets().clear();
            scene.getStylesheets().add(css);

        } catch (Exception e) {
            e.printStackTrace();
        }

        if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getRoot() != null) {
            scene.getRoot().getStyleClass().addAll(rootPane.getStyleClass());

            for (String styleClass : rootPane.getScene().getRoot().getStyleClass()) {
                if (styleClass.startsWith("theme-") && !scene.getRoot().getStyleClass().contains(styleClass)) {
                    scene.getRoot().getStyleClass().add(styleClass);
                }
            }
        }
    }
    /* =========================================================
       UTILIDADES
       ========================================================= */

    private String construirTextoEvento(Calendario evento) {
        if (evento == null) {
            return "--:-- · " + t("calendar.event.untitled");
        }

        String hora = evento.getHora() != null
                ? evento.getHora().toString().substring(0, 5)
                : "--:--";

        String titulo = evento.getTitulo() != null && !evento.getTitulo().isBlank()
                ? evento.getTitulo()
                : t("calendar.event.untitled");

        return hora + " · " + titulo;
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }

        return texto.substring(0, 1).toUpperCase(appLocale) + texto.substring(1);
    }

    private String t(String key) {
        return bundle.getString(key);
    }

    private String tf(String key, Object... args) {
        return MessageFormat.format(bundle.getString(key), args);
    }

    private String formatearFechaLarga(LocalDate fecha) {
        if (fecha == null) {
            return "";
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", appLocale);
        return fecha.format(formatter);
    }
}