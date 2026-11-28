package com.example.takeanote.controller.asignatura;

import com.example.takeanote.controller.asignatura.ia.AiPdfExporter;
import com.example.takeanote.controller.asignatura.ia.AiResultViewBuilder;
import com.example.takeanote.controller.asignatura.ia.AiStudioMode;
import com.example.takeanote.dao.AsignaturaDAO;
import com.example.takeanote.dao.home.TareaDAO;
import com.example.takeanote.model.asignatura.Asignatura;
import com.example.takeanote.model.home.Tarea;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.asignatura.ResumenContentService;
import com.example.takeanote.service.asignatura.ResumenIAService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SubjectsController {

    @FXML private ResourceBundle resources;

    @FXML private BorderPane rootPane;
    @FXML private StackPane contentPane;
    @FXML private VBox subjectsShell;
    @FXML private GridPane subjectsGrid;
    @FXML private VBox fabRail;

    private final AsignaturaDAO asignaturaDAO = new AsignaturaDAO();
    private final TareaDAO tareaDAO = new TareaDAO();
    @FXML
    public void initialize() {
        if (resources == null) {
            resources = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );
        }

        cargarAsignaturas();
    }

    private Integer getIdUsuarioActual() {
        if (!SessionManager.haySesionActiva() || SessionManager.getUsuarioId() == null) {
            System.err.println("No hay sesión activa en SubjectsController.");
            return null;
        }

        return SessionManager.getUsuarioId();
    }

    private void cargarAsignaturas() {
        if (subjectsGrid == null) {
            return;
        }

        subjectsGrid.getChildren().clear();

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return;
        }

        List<Asignatura> asignaturas = asignaturaDAO.obtenerAsignaturas(idUsuarioActual);

        int col = 0;
        int row = 0;

        for (Asignatura asignatura : asignaturas) {
            Node card = createSubjectCard(asignatura);
            subjectsGrid.add(card, col, row);

            col++;

            if (col > 1) {
                col = 0;
                row++;
            }
        }
    }

    private Node createSubjectCard(Asignatura asignatura) {
        HBox card = new HBox(22);
        card.getStyleClass().addAll("subject-card", "folder-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPrefWidth(470);
        card.setMinWidth(470);
        card.setMaxWidth(470);
        card.setMinHeight(170);
        card.setPrefHeight(170);
        card.setMaxHeight(170);

        StackPane iconBox = new StackPane();
        iconBox.getStyleClass().addAll("subject-card-icon-box", "folder-card-icon-box");

        FontIcon folderIcon = new FontIcon("mdi2f-folder");
        folderIcon.getStyleClass().addAll("subject-card-icon", "folder-card-icon");

        iconBox.getChildren().add(folderIcon);

        VBox infoBox = new VBox(9);
        infoBox.getStyleClass().addAll("subject-card-body", "folder-card-body");
        infoBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Label title = new Label(asignatura.getNombre());
        title.getStyleClass().addAll("subject-card-title", "folder-card-title");
        title.setWrapText(true);

        Label subtitle = new Label(tr("subjects.card.subtitle"));
        subtitle.getStyleClass().addAll("subject-card-subtitle", "folder-card-subtitle");
        subtitle.setWrapText(true);

        int totalArchivos = contarArchivosAsignatura(asignatura.getId());

        HBox metaRow = new HBox(7);
        metaRow.getStyleClass().add("subject-card-meta-row");
        metaRow.setAlignment(Pos.CENTER_LEFT);

        FontIcon fileIcon = new FontIcon("mdi2f-file-document-outline");
        fileIcon.getStyleClass().add("subject-card-meta-icon");

        Label meta = new Label(
                totalArchivos + " " + tr(
                        totalArchivos == 1
                                ? "subjects.files.singular"
                                : "subjects.files.plural"
                )
        );
        meta.getStyleClass().add("subject-card-meta");

        metaRow.getChildren().addAll(fileIcon, meta);
        infoBox.getChildren().addAll(title, subtitle, metaRow);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button menuBtn = new Button();
        menuBtn.getStyleClass().add("subject-card-menu-button");
        menuBtn.setFocusTraversable(false);
        menuBtn.setMinSize(34, 34);
        menuBtn.setPrefSize(34, 34);
        menuBtn.setMaxSize(34, 34);

        FontIcon menuIcon = new FontIcon("mdi2d-dots-vertical");
        menuIcon.getStyleClass().add("subject-card-menu-icon");
        menuBtn.setGraphic(menuIcon);

        ContextMenu menu = crearMenuAsignatura(asignatura);

        menuBtn.setOnMouseClicked(e -> e.consume());

        menuBtn.setOnAction(e -> {
            e.consume();

            if (menu.isShowing()) {
                menu.hide();
            } else {
                menu.show(menuBtn, javafx.geometry.Side.BOTTOM, 0, 4);
            }
        });

        card.setOnMouseClicked(e -> {
            if (!menu.isShowing()) {
                showSubjectContent(asignatura);
            }
        });

        card.getChildren().addAll(iconBox, infoBox, spacer, menuBtn);

        return card;
    }
    private ContextMenu crearMenuAsignatura(Asignatura asignatura) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("subject-popup-menu");

        MenuItem abrirItem = new MenuItem(tr("subjects.menu.open"));
        MenuItem editarItem = new MenuItem(tr("subjects.menu.edit"));
        MenuItem eliminarItem = new MenuItem(tr("subjects.menu.delete"));

        abrirItem.getStyleClass().add("subject-popup-item");
        editarItem.getStyleClass().add("subject-popup-item");
        eliminarItem.getStyleClass().add("subject-popup-item");

        abrirItem.setOnAction(e -> showSubjectContent(asignatura));
        editarItem.setOnAction(e -> editarAsignatura(asignatura));
        eliminarItem.setOnAction(e -> eliminarAsignaturaConConfirmacion(asignatura));

        menu.getItems().addAll(abrirItem, editarItem, eliminarItem);

        return menu;
    }
    private void editarAsignatura(Asignatura asignatura) {
        abrirFormularioAsignatura(asignatura);
    }

    private void eliminarAsignaturaConConfirmacion(Asignatura asignatura) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(tr("subjects.delete.title"));
        alert.setHeaderText(tr("subjects.delete.header"));
        alert.setContentText(asignatura.getNombre());

        aplicarEstiloDialog(alert);

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return;
        }

        boolean eliminado = asignaturaDAO.eliminarAsignatura(
                asignatura.getId(),
                idUsuarioActual
        );

        if (eliminado) {
            cargarAsignaturas();
            volverAAsignaturas();
        } else {
            showInfo(tr("subjects.delete.error"));
        }
    }
    private int contarArchivosAsignatura(int idAsignatura) {
        int total = 0;

        total += contarArchivosEnCarpeta(new File("documentos/" + idAsignatura));
        total += contarArchivosEnCarpeta(new File("apuntes/" + idAsignatura));

        return total;
    }

    private int contarArchivosEnCarpeta(File carpeta) {
        if (carpeta == null || !carpeta.exists() || !carpeta.isDirectory()) {
            return 0;
        }

        File[] archivos = carpeta.listFiles(File::isFile);
        return archivos == null ? 0 : archivos.length;
    }

    private void showSubjectContent(Asignatura asignatura) {
        if (fabRail != null) {
            fabRail.setVisible(false);
            fabRail.setManaged(false);
        }

        VBox subjectPage = new VBox(22);
        subjectPage.setPadding(new Insets(28));
        subjectPage.getStyleClass().add("subject-detail-root");

        VBox shell = new VBox(22);
        shell.getStyleClass().add("subject-detail-shell");

        HBox header = new HBox(18);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("subject-detail-header");

        Button backButton = new Button();
        backButton.getStyleClass().add("subject-back-btn");
        backButton.setFocusTraversable(false);

        FontIcon backIcon = new FontIcon("mdi2c-chevron-left");
        backIcon.getStyleClass().add("subject-back-icon");
        backButton.setGraphic(backIcon);
        backButton.setOnAction(e -> volverAAsignaturas());

        VBox titleBox = new VBox(6);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(asignatura.getNombre());
        title.getStyleClass().add("subject-detail-title");

        Label subtitle = new Label(tr("subjects.detail.subtitle"));
        subtitle.getStyleClass().add("subject-detail-subtitle");
        subtitle.setWrapText(true);

        titleBox.getChildren().addAll(title, subtitle);
        header.getChildren().addAll(backButton, titleBox);

        TabPane tabPane = new TabPane();
        tabPane.getStyleClass().add("subject-modern-tabs");
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabTareas = createModernTab(
                tr("subjects.tabs.board"),
                "mdi2v-view-grid-outline",
                createKanbanBoard(asignatura.getId())
        );

        Tab tabDocumentos = createModernTab(
                tr("subjects.tabs.documents"),
                "mdi2f-file-document-outline",
                createDocumentTab(asignatura.getId())
        );

        Tab tabApuntes = createModernTab(
                tr("subjects.tabs.notes"),
                "mdi2p-pencil-outline",
                createNotesTab(asignatura.getId(), asignatura.getNombre())
        );

        Tab tabIA = createModernTab(
                tr("subjects.tabs.ai"),
                "mdi2r-robot-outline",
                createResumenIATab(asignatura.getId(), asignatura.getNombre())
        );

        tabPane.getTabs().addAll(tabTareas, tabDocumentos, tabApuntes, tabIA);

        VBox.setVgrow(tabPane, Priority.ALWAYS);

        shell.getChildren().addAll(header, tabPane);
        subjectPage.getChildren().add(shell);

        contentPane.getChildren().setAll(subjectPage);
    }

    private Tab createModernTab(String text, String iconLiteral, Node content) {
        Tab tab = new Tab();
        tab.setText(text);
        tab.setContent(content);

        FontIcon icon = new FontIcon(iconLiteral);
        icon.getStyleClass().add("subject-tab-icon");

        tab.setGraphic(icon);

        return tab;
    }

    private void volverAAsignaturas() {
        contentPane.getChildren().clear();

        if (subjectsShell != null) {
            contentPane.getChildren().add(subjectsShell);
        } else {
            contentPane.getChildren().add(subjectsGrid);
        }

        if (fabRail != null) {
            fabRail.setVisible(true);
            fabRail.setManaged(true);
        }
    }

    private Node createKanbanBoard(int idAsignatura) {
        VBox boardShell = new VBox(20);
        boardShell.getStyleClass().add("subject-board-shell");

        HBox board = new HBox(0);
        board.getStyleClass().add("subject-kanban-board");
        VBox porHacerColumn = createKanbanColumn(
                tr("subjects.kanban.todo"),
                "Por hacer",
                idAsignatura
        );

        VBox pendienteColumn = createKanbanColumn(
                tr("subjects.kanban.pending"),
                "Pendiente",
                idAsignatura
        );

        VBox enCursoColumn = createKanbanColumn(
                tr("subjects.kanban.progress"),
                "En progreso",
                idAsignatura
        );

        VBox completadaColumn = createKanbanColumn(
                tr("subjects.kanban.done"),
                "Completada",
                idAsignatura
        );

        completadaColumn.getStyleClass().add("subject-kanban-column-last");

        HBox.setHgrow(porHacerColumn, Priority.ALWAYS);
        HBox.setHgrow(pendienteColumn, Priority.ALWAYS);
        HBox.setHgrow(enCursoColumn, Priority.ALWAYS);
        HBox.setHgrow(completadaColumn, Priority.ALWAYS);

        VBox porHacerCards = getCardsBox(porHacerColumn);
        VBox pendienteCards = getCardsBox(pendienteColumn);
        VBox enCursoCards = getCardsBox(enCursoColumn);
        VBox completadaCards = getCardsBox(completadaColumn);

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return boardShell;
        }

        List<Tarea> tareas = tareaDAO.obtenerPorAsignatura(idAsignatura, idUsuarioActual);

        int porHacer = 0;
        int pendientes = 0;
        int enCurso = 0;
        int completadas = 0;

        for (Tarea tarea : tareas) {
            VBox card = createTaskCard(tarea, idAsignatura);
            String estado = tarea.getEstado() == null ? "" : tarea.getEstado().trim();

            if ("Por hacer".equalsIgnoreCase(estado) || estado.isBlank()) {
                porHacerCards.getChildren().add(card);
                porHacer++;
            } else if ("Pendiente".equalsIgnoreCase(estado)) {
                pendienteCards.getChildren().add(card);
                pendientes++;
            } else if ("En progreso".equalsIgnoreCase(estado)) {
                enCursoCards.getChildren().add(card);
                enCurso++;
            } else if ("Completada".equalsIgnoreCase(estado)) {
                completadaCards.getChildren().add(card);
                completadas++;
            } else {
                porHacerCards.getChildren().add(card);
                porHacer++;
            }
        }

        updateKanbanColumnCount(porHacerColumn, porHacer);
        updateKanbanColumnCount(pendienteColumn, pendientes);
        updateKanbanColumnCount(enCursoColumn, enCurso);
        updateKanbanColumnCount(completadaColumn, completadas);

        board.getChildren().addAll(
                porHacerColumn,
                pendienteColumn,
                enCursoColumn,
                completadaColumn
        );

        ScrollPane scroll = new ScrollPane(board);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("subject-board-scroll");

        boardShell.getChildren().add(scroll);

        return boardShell;
    }

    private VBox createKanbanColumn(String title, String estado, int idAsignatura) {
        VBox column = new VBox(16);
        column.getStyleClass().add("subject-kanban-column");
        column.setPrefWidth(300);
        column.setMinWidth(260);
        column.setMaxWidth(Double.MAX_VALUE);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("subject-kanban-column-header");

        Label headerTitle = new Label(title);
        headerTitle.getStyleClass().add("subject-kanban-column-title");

        Label count = new Label("0");
        count.getStyleClass().add("subject-kanban-count");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        header.getChildren().addAll(headerTitle, count, spacer);

        VBox cardsBox = new VBox(14);
        cardsBox.getStyleClass().add("subject-kanban-cards");
        VBox.setVgrow(cardsBox, Priority.ALWAYS);

        Button addBtn = new Button(tr("subjects.kanban.addTask"));
        addBtn.getStyleClass().add("subject-kanban-add-btn");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> abrirFormularioTarea(idAsignatura, estado, null));

        column.getChildren().addAll(header, cardsBox, addBtn);

        return column;
    }
    private VBox getCardsBox(VBox column) {
        for (Node node : column.getChildren()) {
            if (node instanceof VBox vbox
                    && vbox.getStyleClass().contains("subject-kanban-cards")) {
                return vbox;
            }
        }

        VBox fallback = new VBox(12);
        fallback.getStyleClass().add("subject-kanban-cards");
        column.getChildren().add(fallback);

        return fallback;
    }

    private void updateKanbanColumnCount(VBox column, int count) {
        for (Node node : column.lookupAll(".subject-kanban-count")) {
            if (node instanceof Label label) {
                label.setText(String.valueOf(count));
            }
        }
    }

    private VBox createTaskCard(Tarea tarea, int idAsignatura) {
        VBox card = new VBox(12);
        card.getStyleClass().add("subject-task-card");

        HBox top = new HBox(8);
        top.setAlignment(Pos.TOP_LEFT);

        String tituloTexto = tarea.getTipo() != null && !tarea.getTipo().isBlank()
                ? tarea.getTipo()
                : tr("subjects.task.untitled");

        Label titulo = new Label(tituloTexto);
        titulo.getStyleClass().add("subject-task-title");
        titulo.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button menuBtn = new Button();
        menuBtn.getStyleClass().add("subject-task-menu");
        menuBtn.setFocusTraversable(false);

        FontIcon menuIcon = new FontIcon("mdi2d-dots-vertical");
        menuIcon.getStyleClass().add("subject-task-menu-icon");
        menuBtn.setGraphic(menuIcon);

        ContextMenu menu = crearMenuTarea(tarea, idAsignatura);

        menuBtn.setOnMouseClicked(e -> e.consume());

        menuBtn.setOnAction(e -> {
            e.consume();

            if (menu.isShowing()) {
                menu.hide();
            } else {
                menu.show(menuBtn, javafx.geometry.Side.BOTTOM, 0, 4);
            }
        });

        top.getChildren().addAll(titulo, spacer, menuBtn);

        HBox chips = new HBox(8);
        chips.setAlignment(Pos.CENTER_LEFT);

        Label prioridadChip = new Label(prioridadVista(tarea.getPrioridad()));

        prioridadChip.getStyleClass().addAll("subject-task-chip", "subject-task-chip-purple");

        Label estadoChip = new Label(estadoVista(tarea.getEstado()));
        estadoChip.getStyleClass().addAll(
                "subject-task-chip",
                getTaskChipClass(tarea.getEstado())
        );

        chips.getChildren().addAll(prioridadChip, estadoChip);

        String fechaTexto = tr("subjects.task.noDate");

        if (tarea.getFechaFinal() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            fechaTexto = tarea.getFechaFinal().format(formatter);
        }

        Label fecha = new Label(fechaTexto);
        fecha.getStyleClass().add("subject-task-date");

        card.setOnMouseClicked(e -> {
            if (!menu.isShowing()) {
                abrirFormularioTarea(idAsignatura, tarea.getEstado(), tarea);
            }
        });

        card.getChildren().addAll(top, chips, fecha);

        return card;
    }

    private ContextMenu crearMenuTarea(Tarea tarea, int idAsignatura) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("subject-popup-menu");

        MenuItem editarItem = new MenuItem(tr("subjects.task.menu.edit"));
        Menu cambiarEstadoMenu = new Menu(tr("subjects.task.menu.changeStatus"));
        MenuItem eliminarItem = new MenuItem(tr("subjects.task.menu.delete"));

        editarItem.getStyleClass().add("subject-popup-item");
        cambiarEstadoMenu.getStyleClass().add("subject-popup-item");
        eliminarItem.getStyleClass().addAll("subject-popup-item", "subject-popup-danger-item");

        MenuItem porHacerItem = new MenuItem(tr("subjects.task.status.todo"));
        MenuItem pendienteItem = new MenuItem(tr("subjects.task.status.pending"));
        MenuItem enProgresoItem = new MenuItem(tr("subjects.task.status.progress"));
        MenuItem completadaItem = new MenuItem(tr("subjects.task.status.done"));

        porHacerItem.setOnAction(e -> cambiarEstadoTarea(tarea, "Por hacer", idAsignatura));
        pendienteItem.setOnAction(e -> cambiarEstadoTarea(tarea, "Pendiente", idAsignatura));
        enProgresoItem.setOnAction(e -> cambiarEstadoTarea(tarea, "En progreso", idAsignatura));
        completadaItem.setOnAction(e -> cambiarEstadoTarea(tarea, "Completada", idAsignatura));

        cambiarEstadoMenu.getItems().addAll(
                porHacerItem,
                pendienteItem,
                enProgresoItem,
                completadaItem
        );

        editarItem.setOnAction(e -> abrirFormularioTarea(idAsignatura, tarea.getEstado(), tarea));
        eliminarItem.setOnAction(e -> confirmarEliminarTarea(tarea, idAsignatura));

        menu.getItems().addAll(
                editarItem,
                cambiarEstadoMenu,
                new SeparatorMenuItem(),
                eliminarItem
        );

        return menu;
    }
    private void abrirFormularioTarea(int idAsignatura, String estadoInicial, Tarea tareaEditar) {
        boolean modoEdicion = tareaEditar != null;

        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);

        if (rootPane != null && rootPane.getScene() != null) {
            dialogStage.initOwner(rootPane.getScene().getWindow());
        }

        dialogStage.setTitle(modoEdicion
                ? tr("subjects.task.window.edit")
                : tr("subjects.task.window.new")
        );
        dialogStage.setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setPrefWidth(500);
        root.getStyleClass().add("subject-modal-root");

        Label title = new Label(modoEdicion
                ? tr("subjects.task.form.editTitle")
                : tr("subjects.task.form.addTitle")
        );
        title.getStyleClass().add("subject-modal-title");

        Label subtitle = new Label(tr("subjects.task.form.subtitle"));
        subtitle.getStyleClass().add("subject-modal-subtitle");
        subtitle.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(14);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(110);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);

        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Label tituloLabel = new Label(tr("subjects.task.title"));
        tituloLabel.getStyleClass().add("subject-modal-label");

        TextField tituloField = new TextField();
        tituloField.setPromptText(tr("subjects.task.titlePrompt"));
        tituloField.getStyleClass().add("subject-modal-field");
        tituloField.setMaxWidth(Double.MAX_VALUE);

        Label prioridadLabel = new Label(tr("subjects.task.priority"));
        prioridadLabel.getStyleClass().add("subject-modal-label");

        ComboBox<String> prioridadCombo = new ComboBox<>();
        prioridadCombo.getItems().addAll(
                tr("subjects.priority.low"),
                tr("subjects.priority.normal"),
                tr("subjects.priority.high"),
                tr("subjects.priority.urgent")
        );
        prioridadCombo.setValue(tr("subjects.priority.normal"));
        prioridadCombo.getStyleClass().add("subject-modal-field");
        prioridadCombo.setMaxWidth(Double.MAX_VALUE);

        Label estadoLabel = new Label(tr("subjects.task.status"));
        estadoLabel.getStyleClass().add("subject-modal-label");

        ComboBox<String> estadoCombo = new ComboBox<>();
        estadoCombo.getItems().addAll(
                tr("subjects.status.todo"),
                tr("subjects.status.pending"),
                tr("subjects.status.progress"),
                tr("subjects.status.done")
        );
        estadoCombo.setValue(estadoVista(
                estadoInicial == null || estadoInicial.isBlank() ? "Por hacer" : estadoInicial
        ));
        estadoCombo.getStyleClass().add("subject-modal-field");
        estadoCombo.setMaxWidth(Double.MAX_VALUE);

        Label fechaLabel = new Label(tr("subjects.task.finalDate"));
        fechaLabel.getStyleClass().add("subject-modal-label");

        DatePicker fechaPicker = new DatePicker();
        fechaPicker.getStyleClass().add("subject-modal-field");
        fechaPicker.setMaxWidth(Double.MAX_VALUE);

        if (modoEdicion) {
            tituloField.setText(tareaEditar.getTipo());

            prioridadCombo.setValue(prioridadVista(tareaEditar.getPrioridad()));

            estadoCombo.setValue(estadoVista(
                    tareaEditar.getEstado() == null || tareaEditar.getEstado().isBlank()
                            ? "Por hacer"
                            : tareaEditar.getEstado()
            ));

            if (tareaEditar.getFechaFinal() != null) {
                fechaPicker.setValue(tareaEditar.getFechaFinal().toLocalDate());
            }
        }

        form.add(tituloLabel, 0, 0);
        form.add(tituloField, 1, 0);

        form.add(prioridadLabel, 0, 1);
        form.add(prioridadCombo, 1, 1);

        form.add(estadoLabel, 0, 2);
        form.add(estadoCombo, 1, 2);

        form.add(fechaLabel, 0, 3);
        form.add(fechaPicker, 1, 3);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button(tr("common.cancel"));
        cancelBtn.getStyleClass().add("subject-modal-secondary-button");
        cancelBtn.setOnAction(e -> dialogStage.close());

        Button saveBtn = new Button(modoEdicion
                ? tr("common.update")
                : tr("common.save")
        );
        saveBtn.getStyleClass().add("subject-modal-primary-button");

        saveBtn.setDisable(tituloField.getText() == null || tituloField.getText().trim().isEmpty());

        tituloField.textProperty().addListener((obs, oldValue, newValue) ->
                saveBtn.setDisable(newValue == null || newValue.trim().isEmpty())
        );

        saveBtn.setOnAction(e -> {
            String tituloTexto = tituloField.getText() == null ? "" : tituloField.getText().trim();

            if (tituloTexto.isBlank()) {
                return;
            }

            guardarTareaDesdeFormulario(
                    idAsignatura,
                    tareaEditar,
                    modoEdicion,
                    tituloTexto,
                    prioridadBD(prioridadCombo.getValue()),
                    estadoBD(estadoCombo.getValue()),
                    fechaPicker.getValue(),
                    dialogStage
            );
        });

        buttons.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, subtitle, form, buttons);

        Scene scene = new Scene(root, 620, 520);
        aplicarCssAsignatura(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }

    private void guardarTareaDesdeFormulario(
            int idAsignatura,
            Tarea tareaEditar,
            boolean modoEdicion,
            String titulo,
            String prioridad,
            String estado,
            LocalDate fecha,
            Stage dialogStage
    ) {
        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            showInfo("No hay una sesión de usuario activa.");
            return;
        }

        boolean guardado;

        if (modoEdicion) {
            tareaEditar.setTipo(titulo);
            tareaEditar.setPrioridad(prioridad);
            tareaEditar.setEstado(estado);
            tareaEditar.setIdAsignatura(idAsignatura);

            if (fecha != null) {
                tareaEditar.setFechaFinal(fecha.atTime(23, 59));
                tareaEditar.setFechaCalendario(fecha);
            } else {
                tareaEditar.setFechaFinal(null);
                tareaEditar.setFechaCalendario(null);
            }

            guardado = tareaDAO.actualizarTarea(tareaEditar, idUsuarioActual);

        } else {
            guardado = tareaDAO.insertarTarea(
                    titulo,
                    prioridad,
                    fecha,
                    fecha,
                    estado,
                    idAsignatura,
                    idUsuarioActual
            );
        }

        if (guardado) {
            dialogStage.close();
            refrescarAsignatura(idAsignatura);
        } else {
            showInfo("No se pudo guardar la tarea.");
        }
    }

    private void cambiarEstadoTarea(Tarea tarea, String nuevoEstado, int idAsignatura) {
        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            showInfo("No hay una sesión de usuario activa.");
            return;
        }

        boolean actualizado = tareaDAO.actualizarEstadoTarea(
                tarea.getId(),
                nuevoEstado,
                idUsuarioActual
        );

        if (actualizado) {
            refrescarAsignatura(idAsignatura);
        } else {
            showInfo("No se pudo actualizar el estado de la tarea.");
        }
    }

    private void confirmarEliminarTarea(Tarea tarea, int idAsignatura) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Eliminar tarea");
        alert.setHeaderText("¿Quieres eliminar esta tarea?");
        alert.setContentText(tarea.getTipo());

        aplicarEstiloDialog(alert);

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            showInfo("No hay una sesión de usuario activa.");
            return;
        }

        boolean eliminada = tareaDAO.eliminarTarea(tarea.getId(), idUsuarioActual);

        if (eliminada) {
            refrescarAsignatura(idAsignatura);
        } else {
            showInfo(tr("subjects.form.saveError"));
        }
    }

    private void refrescarAsignatura(int idAsignatura) {
        Asignatura asignatura = buscarAsignaturaPorId(idAsignatura);

        if (asignatura != null) {
            showSubjectContent(asignatura);
        } else {
            cargarAsignaturas();
            volverAAsignaturas();
        }
    }

    private Asignatura buscarAsignaturaPorId(int idAsignatura) {
        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return null;
        }

        List<Asignatura> asignaturas = asignaturaDAO.obtenerAsignaturas(idUsuarioActual);

        for (Asignatura asignatura : asignaturas) {
            if (asignatura.getId() == idAsignatura) {
                return asignatura;
            }
        }

        return null;
    }

    private String safeText(String value) {
        return value == null || value.isBlank()
                ? tr("subjects.undefined")
                : value;
    }

    @FXML
    private void addSubject(ActionEvent e) {
        abrirFormularioAsignatura(null);
    }

    private void abrirFormularioAsignatura(Asignatura asignaturaEditar) {
        boolean modoEdicion = asignaturaEditar != null;

        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);

        if (rootPane != null && rootPane.getScene() != null) {
            dialogStage.initOwner(rootPane.getScene().getWindow());
        }

        dialogStage.setTitle(modoEdicion ? tr("subjects.form.editWindowTitle") : tr("subjects.form.newWindowTitle"));
        dialogStage.setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(26));
        root.setPrefWidth(520);
        root.setMaxWidth(520);
        root.setMinWidth(520);
        root.getStyleClass().add("subject-modal-root");

        Label title = new Label(modoEdicion ? tr("subjects.form.editTitle") : tr("subjects.form.addTitle"));
        title.getStyleClass().add("subject-modal-title");

        Label subtitle = new Label(
                modoEdicion
                        ? tr("subjects.form.editSubtitle")
                        : tr("subjects.form.addSubtitle")
        );
        subtitle.getStyleClass().add("subject-modal-subtitle");
        subtitle.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(14);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(90);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);

        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Label nombreLabel = new Label(tr("subjects.form.name"));
        nombreLabel.getStyleClass().add("subject-modal-label");

        TextField nombreField = new TextField();
        nombreField.setPromptText(tr("subjects.form.namePrompt"));
        nombreField.getStyleClass().add("subject-modal-field");
        nombreField.setMaxWidth(Double.MAX_VALUE);

        if (modoEdicion) {
            nombreField.setText(asignaturaEditar.getNombre());
        }

        form.add(nombreLabel, 0, 0);
        form.add(nombreField, 1, 0);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button(tr("common.cancel"));
        cancelBtn.getStyleClass().add("subject-modal-secondary-button");
        cancelBtn.setOnAction(event -> dialogStage.close());

        Button saveBtn = new Button(modoEdicion ? tr("common.update") : tr("common.save"));
        saveBtn.getStyleClass().add("subject-modal-primary-button");

        saveBtn.setDisable(nombreField.getText() == null || nombreField.getText().trim().isEmpty());

        nombreField.textProperty().addListener((obs, oldValue, newValue) ->
                saveBtn.setDisable(newValue == null || newValue.trim().isEmpty())
        );

        saveBtn.setOnAction(event -> {
            String nombre = nombreField.getText() == null ? "" : nombreField.getText().trim();

            if (nombre.isBlank()) {
                return;
            }

            Integer idUsuarioActual = getIdUsuarioActual();

            if (idUsuarioActual == null) {
                showInfo(tr("subjects.error.noActiveSession"));
                return;
            }

            boolean guardado;

            if (modoEdicion) {
                guardado = asignaturaDAO.actualizarNombreAsignatura(
                        asignaturaEditar.getId(),
                        nombre,
                        idUsuarioActual
                );
            } else {
                Asignatura nueva = asignaturaDAO.crearAsignatura(
                        nombre,
                        idUsuarioActual
                );

                guardado = nueva != null;
            }

            if (guardado) {
                dialogStage.close();
                cargarAsignaturas();
            } else {
                showInfo(tr("subjects.form.saveError"));
            }
        });

        buttons.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, subtitle, form, buttons);

        Scene scene = new Scene(root, 520, 275);
        aplicarCssAsignatura(scene);

        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }
    private StackPane createDocumentTab(int idAsignatura) {
        BorderPane layout = new BorderPane();
        layout.setPadding(new Insets(20, 20, 80, 20));
        layout.setMaxWidth(Double.MAX_VALUE);
        layout.setMaxHeight(Double.MAX_VALUE);

        Label title = new Label(tr("subjects.documents.title"));
        title.getStyleClass().add("section-title");

        BorderPane.setMargin(title, new Insets(0, 0, 16, 0));
        layout.setTop(title);

        VBox lista = new VBox(10);
        lista.setId("documentsList");
        lista.setFillWidth(true);
        lista.setMaxWidth(Double.MAX_VALUE);

        cargarDocumentosGuardados(lista, idAsignatura);

        ScrollPane documentsScroll = new ScrollPane(lista);
        documentsScroll.setFitToWidth(true);
        documentsScroll.setFitToHeight(false);
        documentsScroll.setPannable(true);
        documentsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        documentsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        documentsScroll.setMaxWidth(Double.MAX_VALUE);
        documentsScroll.setMaxHeight(Double.MAX_VALUE);
        documentsScroll.getStyleClass().add("resumen-scroll");

        layout.setCenter(documentsScroll);

        Button addButton = new Button("+");
        addButton.getStyleClass().add("fab-circle");
        addButton.setOnAction(e -> subirDocumento(lista, idAsignatura));

        StackPane root = new StackPane();
        root.setMaxWidth(Double.MAX_VALUE);
        root.setMaxHeight(Double.MAX_VALUE);
        root.getChildren().addAll(layout, addButton);

        StackPane.setAlignment(addButton, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(addButton, new Insets(20));

        return root;
    }

    private void subirDocumento(VBox lista, int idAsignatura) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(tr("subjects.documents.fileChooser.title"));

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(tr("subjects.documents.filter.pdf"), "*.pdf"),
                new FileChooser.ExtensionFilter(tr("subjects.documents.filter.text"), "*.txt"),
                new FileChooser.ExtensionFilter(tr("subjects.documents.filter.all"), "*.*")
        );

        File file = fileChooser.showOpenDialog(rootPane.getScene().getWindow());

        if (file == null) {
            return;
        }

        try {
            File carpeta = new File("documentos/" + idAsignatura);

            if (!carpeta.exists()) {
                carpeta.mkdirs();
            }

            File destino = new File(carpeta, file.getName());

            Files.copy(
                    file.toPath(),
                    destino.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );

            cargarDocumentosGuardados(lista, idAsignatura);

        } catch (Exception ex) {
            ex.printStackTrace();
            showInfo(tr("subjects.documents.uploadError"));
        }
    }

    private HBox createDocumentItem(File archivo, VBox lista, int idAsignatura) {
        HBox item = new HBox(10);
        item.getStyleClass().add("document-item");
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(10, 14, 10, 14));

        Label nombre = new Label(archivo.getName());
        nombre.getStyleClass().add("document-item-text");
        nombre.setWrapText(true);
        HBox.setHgrow(nombre, Priority.ALWAYS);

        Button abrirBtn = new Button("Abrir");
        abrirBtn.getStyleClass().add("primary-button");

        Button borrarBtn = new Button("Borrar");
        borrarBtn.getStyleClass().add("subject-modal-secondary-button");

        abrirBtn.setOnAction(e -> abrirDocumento(archivo));

        borrarBtn.setOnAction(e -> {
            e.consume();
            confirmarEliminarDocumento(archivo, lista, idAsignatura);
        });

        item.setOnMouseClicked(e -> abrirDocumento(archivo));

        item.getChildren().addAll(nombre, abrirBtn, borrarBtn);

        return item;
    }

    private void abrirDocumento(File archivo) {
        try {
            if (archivo.exists()) {
                java.awt.Desktop.getDesktop().open(archivo);
            }
        } catch (Exception e) {
            e.printStackTrace();
            showInfo(tr("subjects.documents.openError"));
        }
    }

    private void cargarDocumentosGuardados(VBox lista, int idAsignatura) {
        lista.getChildren().clear();

        File carpetaDocumentos = new File("documentos/" + idAsignatura);
        File carpetaApuntes = new File("apuntes/" + idAsignatura);

        boolean hayArchivos = false;

        hayArchivos = cargarArchivosDeCarpetaEnLista(lista, carpetaDocumentos, idAsignatura) || hayArchivos;
        hayArchivos = cargarArchivosDeCarpetaEnLista(lista, carpetaApuntes, idAsignatura) || hayArchivos;

        if (!hayArchivos) {
            Label empty = new Label(tr("subjects.documents.emptyCombined"));
            empty.getStyleClass().add("subject-subtitle");
            empty.setWrapText(true);
            lista.getChildren().add(empty);
        }
    }

    private boolean cargarArchivosDeCarpetaEnLista(VBox lista, File carpeta, int idAsignatura) {
        if (carpeta == null || !carpeta.exists() || !carpeta.isDirectory()) {
            return false;
        }

        File[] archivos = carpeta.listFiles(File::isFile);

        if (archivos == null || archivos.length == 0) {
            return false;
        }

        Arrays.sort(archivos, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        for (File archivo : archivos) {
            lista.getChildren().add(createDocumentItem(archivo, lista, idAsignatura));
        }

        return true;
    }

    private void confirmarEliminarDocumento(File archivo, VBox lista, int idAsignatura) {
        if (archivo == null || !archivo.exists()) {
            showInfo(tr("subjects.documents.notFound"));
            cargarDocumentosGuardados(lista, idAsignatura);
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(tr("subjects.documents.deleteTitle"));
        alert.setHeaderText(tr("subjects.documents.deleteHeader"));
        alert.setContentText(archivo.getName());

        aplicarEstiloDialog(alert);

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            Files.deleteIfExists(archivo.toPath());
            cargarDocumentosGuardados(lista, idAsignatura);
            showInfo(tr("subjects.documents.deleted"));

        } catch (Exception ex) {
            ex.printStackTrace();
            showInfo(tr("subjects.documents.deleteError"));
        }
    }
    @FXML
    private void deleteMode(ActionEvent e) {
        System.out.println("Modo borrar activado");
    }

    private Node createNotesTab(int idAsignatura, String nombreAsignatura) {
        VBox root = new VBox(16);
        root.setPadding(new Insets(20));

        Label title = new Label(tr("subjects.notes.title"));
        title.getStyleClass().add("section-title");

        Label subtitle = new Label(trf("subjects.notes.subtitle", nombreAsignatura));
        subtitle.getStyleClass().add("subject-subtitle");

        File[] archivoActual = {getArchivoPrincipalApuntes(idAsignatura)};

        Label archivoActualLabel = new Label(trf("subjects.notes.currentFile", archivoActual[0].getName()));
        archivoActualLabel.getStyleClass().add("subject-status-label");

        Label tituloApunteLabel = new Label(tr("subjects.notes.noteTitle"));
        tituloApunteLabel.getStyleClass().add("subject-modal-label");

        TextField tituloApunteField = new TextField();
        tituloApunteField.setPromptText(tr("subjects.notes.titlePrompt"));
        tituloApunteField.getStyleClass().add("subject-modal-field");
        tituloApunteField.setMaxWidth(Double.MAX_VALUE);

        TextArea notesArea = new TextArea();
        notesArea.setPromptText(tr("subjects.notes.prompt"));
        notesArea.setWrapText(true);
        notesArea.setPrefRowCount(22);
        VBox.setVgrow(notesArea, Priority.ALWAYS);
        notesArea.getStyleClass().add("subject-notes-area");

        String apunteGuardado = leerArchivoTexto(archivoActual[0]);
        tituloApunteField.setText(extraerTituloApunte(apunteGuardado));
        notesArea.setText(extraerContenidoApunte(apunteGuardado));

        Label statusLabel = new Label();
        statusLabel.getStyleClass().add("subject-status-label");

        VBox savedNotesList = new VBox(8);
        savedNotesList.getStyleClass().add("resumen-sources-list");

        cargarListaApuntes(
                savedNotesList,
                idAsignatura,
                notesArea,
                archivoActualLabel,
                archivoActual,
                tituloApunteField
        );

        Button newBtn = new Button(tr("subjects.notes.new"));
        newBtn.getStyleClass().add("primary-button");

        Button saveBtn = new Button(tr("subjects.notes.save"));
        saveBtn.getStyleClass().add("primary-button");

        Button saveAsBtn = new Button(tr("subjects.notes.saveAsNew"));
        saveAsBtn.getStyleClass().add("primary-button");

        Button exportDocBtn = new Button(tr("subjects.notes.addToDocuments"));
        exportDocBtn.getStyleClass().add("primary-button");

        newBtn.setOnAction(e -> {
            tituloApunteField.clear();
            notesArea.clear();

            File nuevoArchivo = new File(
                    getCarpetaApuntes(idAsignatura),
                    crearNombreApunte(nombreAsignatura)
            );

            archivoActual[0] = nuevoArchivo;
            archivoActualLabel.setText("Archivo actual: " + archivoActual[0].getName());
            statusLabel.setText("Nuevo apunte preparado.");
        });

        saveBtn.setOnAction(e -> {
            try {
                String contenidoFinal = construirContenidoApunte(
                        normalizarTituloApunte(tituloApunteField.getText()),
                        notesArea.getText()
                );

                guardarApunteEnArchivo(archivoActual[0], contenidoFinal);
                exportarApunteADocumentos(idAsignatura, archivoActual[0], contenidoFinal);

                cargarListaApuntes(
                        savedNotesList,
                        idAsignatura,
                        notesArea,
                        archivoActualLabel,
                        archivoActual,
                        tituloApunteField
                );

                statusLabel.setText("Apunte guardado y añadido a Documentos.");

            } catch (Exception ex) {
                ex.printStackTrace();
                statusLabel.setText("No se pudo guardar el apunte.");
            }
        });

        saveAsBtn.setOnAction(e -> {
            try {
                File nuevoArchivo = new File(
                        getCarpetaApuntes(idAsignatura),
                        crearNombreApunte(nombreAsignatura)
                );

                archivoActual[0] = nuevoArchivo;

                String contenidoFinal = construirContenidoApunte(
                        normalizarTituloApunte(tituloApunteField.getText()),
                        notesArea.getText()
                );

                guardarApunteEnArchivo(archivoActual[0], contenidoFinal);
                exportarApunteADocumentos(idAsignatura, archivoActual[0], contenidoFinal);

                archivoActualLabel.setText("Archivo actual: " + archivoActual[0].getName());

                cargarListaApuntes(
                        savedNotesList,
                        idAsignatura,
                        notesArea,
                        archivoActualLabel,
                        archivoActual,
                        tituloApunteField
                );

                statusLabel.setText("Nuevo apunte guardado y añadido a Documentos.");

            } catch (Exception ex) {
                ex.printStackTrace();
                statusLabel.setText("No se pudo guardar el nuevo apunte.");
            }
        });

        exportDocBtn.setOnAction(e -> {
            try {
                String contenidoFinal = construirContenidoApunte(
                        normalizarTituloApunte(tituloApunteField.getText()),
                        notesArea.getText()
                );

                exportarApunteADocumentos(idAsignatura, archivoActual[0], contenidoFinal);
                statusLabel.setText("Apunte añadido a Documentos.");

            } catch (Exception ex) {
                ex.printStackTrace();
                statusLabel.setText("No se pudo añadir a Documentos.");
            }
        });

        FlowPane actions = new FlowPane(10, 10);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(newBtn, saveBtn, saveAsBtn, exportDocBtn);

        VBox editorPanel = new VBox(10);
        HBox.setHgrow(editorPanel, Priority.ALWAYS);
        editorPanel.getChildren().addAll(
                archivoActualLabel,
                tituloApunteLabel,
                tituloApunteField,
                notesArea,
                actions,
                statusLabel
        );

        VBox sidePanel = new VBox(12);
        sidePanel.setMinWidth(260);
        sidePanel.setPrefWidth(260);
        sidePanel.setMaxWidth(300);
        sidePanel.getStyleClass().add("resumen-card");

        Label sideTitle = new Label(tr("subjects.notes.savedTitle"));
        sideTitle.getStyleClass().add("resumen-card-title");

        Label sideSubtitle = new Label(tr("subjects.notes.savedSubtitle"));
        sideSubtitle.getStyleClass().add("subject-subtitle");
        sideSubtitle.setWrapText(true);

        ScrollPane savedNotesScroll = new ScrollPane(savedNotesList);
        savedNotesScroll.setFitToWidth(true);
        savedNotesScroll.setPrefHeight(420);
        savedNotesScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        savedNotesScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        savedNotesScroll.getStyleClass().add("resumen-scroll");

        sidePanel.getChildren().addAll(sideTitle, sideSubtitle, savedNotesScroll);
        HBox mainLayout = new HBox(16, editorPanel, sidePanel);
        VBox.setVgrow(mainLayout, Priority.ALWAYS);

        root.getChildren().addAll(title, subtitle, mainLayout);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        return scroll;
    }



    private String cargarApunteGuardado(int idAsignatura) {
        return leerArchivoTexto(getArchivoPrincipalApuntes(idAsignatura));
    }

    private File getCarpetaApuntes(int idAsignatura) {
        return new File("apuntes/" + idAsignatura);
    }

    private File getArchivoPrincipalApuntes(int idAsignatura) {
        return new File(getCarpetaApuntes(idAsignatura), "apuntes.txt");
    }

    private String leerArchivoTexto(File archivo) {
        try {
            if (archivo != null && archivo.exists() && archivo.isFile()) {
                return Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return "";
    }

    private String prioridadVista(String prioridadBD) {
        if (prioridadBD == null || prioridadBD.isBlank()) {
            return tr("subjects.priority.normal");
        }

        return switch (prioridadBD.trim()) {
            case "Baja" -> tr("subjects.priority.low");
            case "Normal" -> tr("subjects.priority.normal");
            case "Alta" -> tr("subjects.priority.high");
            case "Urgente" -> tr("subjects.priority.urgent");
            default -> prioridadBD;
        };
    }

    private String prioridadBD(String prioridadVista) {
        if (prioridadVista == null || prioridadVista.isBlank()) {
            return "Normal";
        }

        if (prioridadVista.equals(tr("subjects.priority.low"))) {
            return "Baja";
        }

        if (prioridadVista.equals(tr("subjects.priority.normal"))) {
            return "Normal";
        }

        if (prioridadVista.equals(tr("subjects.priority.high"))) {
            return "Alta";
        }

        if (prioridadVista.equals(tr("subjects.priority.urgent"))) {
            return "Urgente";
        }

        return prioridadVista;
    }

    private String estadoVista(String estadoBD) {
        if (estadoBD == null || estadoBD.isBlank()) {
            return tr("subjects.status.todo");
        }

        return switch (estadoBD.trim()) {
            case "Por hacer" -> tr("subjects.status.todo");
            case "Pendiente" -> tr("subjects.status.pending");
            case "En progreso" -> tr("subjects.status.progress");
            case "Completada" -> tr("subjects.status.done");
            default -> estadoBD;
        };
    }

    private String estadoBD(String estadoVista) {
        if (estadoVista == null || estadoVista.isBlank()) {
            return "Por hacer";
        }

        if (estadoVista.equals(tr("subjects.status.todo"))) {
            return "Por hacer";
        }

        if (estadoVista.equals(tr("subjects.status.pending"))) {
            return "Pendiente";
        }

        if (estadoVista.equals(tr("subjects.status.progress"))) {
            return "En progreso";
        }

        if (estadoVista.equals(tr("subjects.status.done"))) {
            return "Completada";
        }

        return estadoVista;
    }

    private void guardarApunteEnArchivo(File archivo, String contenido) throws Exception {
        if (archivo == null) {
            throw new IllegalArgumentException("El archivo de apunte no puede ser null.");
        }

        File carpeta = archivo.getParentFile();

        if (carpeta != null && !carpeta.exists()) {
            carpeta.mkdirs();
        }

        Files.writeString(
                archivo.toPath(),
                contenido == null ? "" : contenido,
                StandardCharsets.UTF_8
        );
    }

    private void exportarApunteADocumentos(
            int idAsignatura,
            File archivoApunte,
            String contenido
    ) throws Exception {
        File carpetaDocumentos = new File("documentos/" + idAsignatura);

        if (!carpetaDocumentos.exists()) {
            carpetaDocumentos.mkdirs();
        }

        String nombreArchivo = archivoApunte == null
                ? "apuntes.txt"
                : archivoApunte.getName();

        File destino = new File(carpetaDocumentos, nombreArchivo);

        Files.writeString(
                destino.toPath(),
                contenido == null ? "" : contenido,
                StandardCharsets.UTF_8
        );
    }

    private void cargarListaApuntes(
            VBox lista,
            int idAsignatura,
            TextArea notesArea,
            Label archivoActualLabel,
            File[] archivoActual,
            TextField tituloApunteField
    ) {
        lista.getChildren().clear();

        File carpeta = getCarpetaApuntes(idAsignatura);

        if (!carpeta.exists() || !carpeta.isDirectory()) {
            Label empty = new Label("Todavía no hay apuntes guardados.");
            empty.getStyleClass().add("subject-subtitle");
            empty.setWrapText(true);
            lista.getChildren().add(empty);
            return;
        }

        File[] archivos = carpeta.listFiles((dir, name) ->
                name != null && name.toLowerCase().endsWith(".txt")
        );

        if (archivos == null || archivos.length == 0) {
            Label empty = new Label("Todavía no hay apuntes guardados.");
            empty.getStyleClass().add("subject-subtitle");
            empty.setWrapText(true);
            lista.getChildren().add(empty);
            return;
        }

        Arrays.sort(archivos, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        for (File archivo : archivos) {
            lista.getChildren().add(
                    createSavedNoteItem(
                            archivo,
                            lista,
                            idAsignatura,
                            notesArea,
                            archivoActualLabel,
                            archivoActual,
                            tituloApunteField
                    )
            );
        }
    }

    private HBox createSavedNoteItem(
            File archivo,
            VBox lista,
            int idAsignatura,
            TextArea notesArea,
            Label archivoActualLabel,
            File[] archivoActual,
            TextField tituloApunteField
    ) {
        HBox item = new HBox(8);
        item.setAlignment(Pos.CENTER_LEFT);
        item.getStyleClass().add("document-item");
        item.setPadding(new Insets(8, 10, 8, 10));

        String contenido = leerArchivoTexto(archivo);
        String titulo = extraerTituloApunte(contenido);

        if (titulo.isBlank()) {
            titulo = archivo.getName();
        }

        Label nombre = new Label(titulo);
        nombre.getStyleClass().add("document-item-text");
        nombre.setWrapText(true);
        HBox.setHgrow(nombre, Priority.ALWAYS);

        Button abrirBtn = new Button(tr("subjects.documents.open"));
        abrirBtn.getStyleClass().add("primary-button");

        Button borrarBtn = new Button(tr("subjects.documents.delete"));
        borrarBtn.getStyleClass().add("subject-modal-secondary-button");

        Runnable abrirAccion = () -> {
            String contenidoArchivo = leerArchivoTexto(archivo);

            archivoActual[0] = archivo;
            tituloApunteField.setText(extraerTituloApunte(contenidoArchivo));
            notesArea.setText(extraerContenidoApunte(contenidoArchivo));
            archivoActualLabel.setText("Archivo actual: " + archivo.getName());
        };

        abrirBtn.setOnAction(e -> abrirAccion.run());

        borrarBtn.setOnAction(e -> {
            e.consume();

            confirmarEliminarApunte(
                    archivo,
                    lista,
                    idAsignatura,
                    notesArea,
                    archivoActualLabel,
                    archivoActual,
                    tituloApunteField
            );
        });

        item.setOnMouseClicked(e -> abrirAccion.run());

        item.getChildren().addAll(nombre, abrirBtn, borrarBtn);

        return item;
    }

    private void confirmarEliminarApunte(
            File archivo,
            VBox lista,
            int idAsignatura,
            TextArea notesArea,
            Label archivoActualLabel,
            File[] archivoActual,
            TextField tituloApunteField
    ) {
        if (archivo == null || !archivo.exists()) {
            showInfo("El apunte ya no existe.");
            cargarListaApuntes(
                    lista,
                    idAsignatura,
                    notesArea,
                    archivoActualLabel,
                    archivoActual,
                    tituloApunteField
            );
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Eliminar apunte");
        alert.setHeaderText("¿Quieres borrar este apunte?");
        alert.setContentText(archivo.getName());

        aplicarEstiloDialog(alert);

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            Files.deleteIfExists(archivo.toPath());

            File copiaEnDocumentos = new File(
                    "documentos/" + idAsignatura,
                    archivo.getName()
            );

            Files.deleteIfExists(copiaEnDocumentos.toPath());

            if (archivoActual[0] != null && archivoActual[0].equals(archivo)) {
                archivoActual[0] = getArchivoPrincipalApuntes(idAsignatura);
                tituloApunteField.clear();
                notesArea.clear();
                archivoActualLabel.setText("Archivo actual: " + archivoActual[0].getName());
            }

            cargarListaApuntes(
                    lista,
                    idAsignatura,
                    notesArea,
                    archivoActualLabel,
                    archivoActual,
                    tituloApunteField
            );

            showInfo("Apunte borrado correctamente.");

        } catch (Exception ex) {
            ex.printStackTrace();
            showInfo("No se pudo borrar el apunte.");
        }
    }

    private String construirContenidoApunte(String titulo, String contenido) {
        String contenidoLimpio = contenido == null ? "" : contenido.trim();
        return "# " + normalizarTituloApunte(titulo) + "\n\n" + contenidoLimpio;
    }

    private String normalizarTituloApunte(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            return "Sin título";
        }

        return titulo.trim();
    }

    private String extraerTituloApunte(String contenido) {
        if (contenido == null || contenido.isBlank()) {
            return "";
        }

        String[] lineas = contenido.split("\\R", 2);

        if (lineas.length > 0 && lineas[0].startsWith("# ")) {
            return lineas[0].substring(2).trim();
        }

        return "";
    }

    private String extraerContenidoApunte(String contenido) {
        if (contenido == null || contenido.isBlank()) {
            return "";
        }

        String[] partes = contenido.split("\\R\\R", 2);

        if (partes.length == 2 && partes[0].startsWith("# ")) {
            return partes[1];
        }

        return contenido;
    }

    private String crearNombreApunte(String nombreAsignatura) {
        String base = normalizarNombreArchivo(nombreAsignatura);

        String fecha = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));

        return "apunte-" + base + "-" + fecha + ".txt";
    }

    private String normalizarNombreArchivo(String texto) {
        if (texto == null || texto.isBlank()) {
            return "asignatura";
        }

        String limpio = texto
                .trim()
                .toLowerCase()
                .replaceAll("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ]+", "-")
                .replaceAll("^-+", "")
                .replaceAll("-+$", "");

        return limpio.isBlank() ? "asignatura" : limpio;
    }

    private Node createResumenIATab(int idAsignatura, String nombreAsignatura) {
        VBox content = new VBox(16);
        content.setPadding(new Insets(20));
        content.getStyleClass().add("resumen-ia-root");

        Label title = new Label(tr("subjects.ai.title"));
        title.getStyleClass().add("section-title");

        Label subtitle = new Label(tr("subjects.ai.subtitle"));
        subtitle.getStyleClass().add("subject-subtitle");
        subtitle.setWrapText(true);

        ToggleGroup modeGroup = new ToggleGroup();
        AiStudioMode[] selectedMode = {AiStudioMode.SUMMARY};

        String[] ultimoResultado = {""};

        Label selectedModeLabel = new Label(
                trf("subjects.ai.studio.selected", tr(selectedMode[0].titleKey))
        );
        selectedModeLabel.getStyleClass().add("resumen-mode-label");

        VBox studioSidePanel = new VBox(12);
        studioSidePanel.getStyleClass().add("resumen-studio-side-panel");
        studioSidePanel.setMinWidth(250);
        studioSidePanel.setPrefWidth(250);
        studioSidePanel.setMaxWidth(250);

        Label studioTitle = new Label(tr("subjects.ai.studio.title"));
        studioTitle.getStyleClass().add("resumen-studio-title");

        VBox studioOptions = new VBox(10);
        studioOptions.getStyleClass().add("resumen-studio-options");

        addStudioOption(studioOptions, modeGroup, AiStudioMode.SUMMARY);
        addStudioOption(studioOptions, modeGroup, AiStudioMode.PRESENTATION);
        addStudioOption(studioOptions, modeGroup, AiStudioMode.MIND_MAP);
        addStudioOption(studioOptions, modeGroup, AiStudioMode.FLASHCARDS);
        addStudioOption(studioOptions, modeGroup, AiStudioMode.QUIZ);

        studioSidePanel.getChildren().addAll(
                studioTitle,
                selectedModeLabel,
                studioOptions
        );

        VBox sourcesBox = new VBox(10);
        sourcesBox.getStyleClass().add("resumen-card");

        Label sourcesTitle = new Label(tr("subjects.ai.sources.title"));
        sourcesTitle.getStyleClass().add("resumen-card-title");

        VBox documentsList = new VBox(8);
        documentsList.getStyleClass().add("resumen-sources-list");

        cargarDocumentosParaResumen(documentsList, idAsignatura);

        CheckBox includeNotesCheck = new CheckBox(tr("subjects.ai.sources.includeNotes"));
        includeNotesCheck.getStyleClass().add("auth-check");

        ScrollPane sourcesScroll = new ScrollPane(documentsList);
        sourcesScroll.setFitToWidth(true);
        sourcesScroll.setPrefHeight(220);
        sourcesScroll.setMinHeight(140);
        sourcesScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sourcesScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sourcesScroll.getStyleClass().add("resumen-scroll");

        sourcesBox.getChildren().addAll(
                sourcesTitle,
                sourcesScroll,
                includeNotesCheck
        );

        VBox instructionsBox = new VBox(10);
        instructionsBox.getStyleClass().add("resumen-card");

        Label instructionsTitle = new Label(tr("subjects.ai.instructions.title"));
        instructionsTitle.getStyleClass().add("resumen-card-title");

        TextArea instructionsArea = new TextArea();
        instructionsArea.setWrapText(true);
        instructionsArea.setPrefRowCount(4);
        instructionsArea.setPromptText(tr("subjects.ai.instructions.prompt"));
        instructionsArea.getStyleClass().add("subject-notes-area");

        instructionsBox.getChildren().addAll(instructionsTitle, instructionsArea);

        VBox resultBox = new VBox(10);
        resultBox.getStyleClass().add("resumen-card");

        Label resultTitle = new Label(tr("subjects.ai.result.title"));
        resultTitle.getStyleClass().add("resumen-card-title");

        VBox resultContainer = new VBox(12);
        resultContainer.setPadding(new Insets(8));
        resultContainer.getChildren().setAll(
                AiResultViewBuilder.build(
                        selectedMode[0],
                        tr(selectedMode[0].resultPromptKey),
                        this::tr
                )
        );

        ScrollPane resultScroll = new ScrollPane(resultContainer);
        resultScroll.setFitToWidth(false);
        resultScroll.setPrefHeight(520);
        resultScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        resultScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button generateBtn = new Button(tr(selectedMode[0].buttonKey));
        generateBtn.getStyleClass().add("primary-button");

        Button copyBtn = new Button(tr("subjects.ai.action.copy"));
        copyBtn.getStyleClass().add("primary-button");
        copyBtn.setDisable(true);

        Button pdfBtn = new Button(tr("subjects.ai.action.savePdf"));
        pdfBtn.getStyleClass().add("primary-button");
        pdfBtn.setDisable(true);

        ProgressIndicator progress = new ProgressIndicator();
        progress.setPrefSize(30, 30);
        progress.setVisible(false);
        progress.setManaged(false);

        ResumenContentService contentService = new ResumenContentService();
        ResumenIAService iaService = new ResumenIAService();

        modeGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                if (oldToggle != null) {
                    oldToggle.setSelected(true);
                }
                return;
            }

            selectedMode[0] = (AiStudioMode) newToggle.getUserData();
            ultimoResultado[0] = "";

            selectedModeLabel.setText(
                    trf("subjects.ai.studio.selected", tr(selectedMode[0].titleKey))
            );

            generateBtn.setText(tr(selectedMode[0].buttonKey));

            resultContainer.getChildren().setAll(
                    AiResultViewBuilder.build(
                            selectedMode[0],
                            tr(selectedMode[0].resultPromptKey),
                            this::tr
                    )
            );

            copyBtn.setDisable(true);
            pdfBtn.setDisable(true);
        });

        generateBtn.setOnAction(e -> {
            List<String> selectedFiles = getSelectedDocumentNames(documentsList);
            boolean includeNotes = includeNotesCheck.isSelected();

            String instrucciones = instructionsArea.getText() == null
                    ? ""
                    : instructionsArea.getText().trim();

            AiStudioMode mode = selectedMode[0];

            progress.setVisible(true);
            progress.setManaged(true);
            generateBtn.setDisable(true);
            copyBtn.setDisable(true);
            pdfBtn.setDisable(true);

            resultContainer.getChildren().setAll(
                    AiResultViewBuilder.build(
                            selectedMode[0],
                            tr("subjects.ai.generating"),
                            this::tr
                    )
            );

            Task<String> task = new Task<>() {
                @Override
                protected String call() throws Exception {
                    String notesText = includeNotes
                            ? cargarApunteGuardado(idAsignatura)
                            : "";

                    String contenido = contentService.buildSelectedContent(
                            idAsignatura,
                            selectedFiles,
                            includeNotes,
                            notesText
                    );

                    if (contenido == null || contenido.isBlank()) {
                        return tr("subjects.ai.error.noContent");
                    }

                    if (contenido.length() > 12000) {
                        contenido = contenido.substring(0, 12000);
                    }

                    if (!iaService.isConfigured()) {
                        return tr("subjects.ai.error.missingApiKey");
                    }

                    return iaService.generarMaterial(
                            contenido,
                            instrucciones,
                            mode.id,
                            tr(mode.titleKey),
                            nombreAsignatura,
                            tr("language.name")
                    );
                }
            };

            task.setOnSucceeded(ev -> {
                String resultado = task.getValue();

                ultimoResultado[0] = resultado == null ? "" : resultado;

                resultContainer.getChildren().setAll(
                        AiResultViewBuilder.build(
                                selectedMode[0],
                                ultimoResultado[0],
                                this::tr
                        )
                );

                progress.setVisible(false);
                progress.setManaged(false);
                generateBtn.setDisable(false);

                boolean resultadoValido = ultimoResultado[0] != null
                        && !ultimoResultado[0].isBlank()
                        && !ultimoResultado[0].equals(tr("subjects.ai.error.noContent"))
                        && !ultimoResultado[0].equals(tr("subjects.ai.error.missingApiKey"));

                copyBtn.setDisable(!resultadoValido);
                pdfBtn.setDisable(!resultadoValido);

                if (resultadoValido) {
                    showInfo("Material generado correctamente. Puedes copiarlo o guardarlo como PDF.");
                }
            });

            task.setOnFailed(ev -> {
                String errorText = tr("subjects.ai.error.generic")
                        + "\n\n"
                        + cleanError(task.getException());

                ultimoResultado[0] = errorText;

                resultContainer.getChildren().setAll(
                        AiResultViewBuilder.build(
                                selectedMode[0],
                                errorText,
                                this::tr
                        )
                );

                progress.setVisible(false);
                progress.setManaged(false);
                generateBtn.setDisable(false);

                if (task.getException() != null) {
                    task.getException().printStackTrace();
                }
            });

            Thread thread = new Thread(task, "takeanote-gemini-generator");
            thread.setDaemon(true);
            thread.start();
        });

        copyBtn.setOnAction(e -> {
            ClipboardContent clipboardContent = new ClipboardContent();
            clipboardContent.putString(ultimoResultado[0]);
            Clipboard.getSystemClipboard().setContent(clipboardContent);
        });

        pdfBtn.setOnAction(e -> {
            try {
                if (ultimoResultado[0] == null || ultimoResultado[0].isBlank()) {
                    showInfo("Primero genera un resultado con IA.");
                    return;
                }

                File pdf = AiPdfExporter.guardarResultadoEnPdf(
                        idAsignatura,
                        nombreAsignatura,
                        selectedMode[0],
                        tr(selectedMode[0].titleKey),
                        ultimoResultado[0]
                );

                showInfo("Material generado y guardado en Documentos:\n" + pdf.getName());

            } catch (Exception ex) {
                ex.printStackTrace();
                showInfo("No se pudo guardar el PDF.");
            }
        });

        actions.getChildren().addAll(generateBtn, copyBtn, pdfBtn, progress);

        resultBox.getChildren().addAll(resultTitle, resultScroll, actions);

        VBox workPanel = new VBox(16);
        workPanel.getStyleClass().add("resumen-work-panel");
        HBox.setHgrow(workPanel, Priority.ALWAYS);
        workPanel.getChildren().addAll(sourcesBox, instructionsBox, resultBox);

        HBox studioLayout = new HBox(16);
        studioLayout.getStyleClass().add("resumen-studio-layout");
        studioLayout.getChildren().addAll(studioSidePanel, workPanel);

        content.getChildren().addAll(title, subtitle, studioLayout);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.getStyleClass().add("resumen-scroll");

        return scrollPane;
    }

    private void addStudioOption(VBox container, ToggleGroup group, AiStudioMode mode) {
        ToggleButton button = new ToggleButton();
        button.setToggleGroup(group);
        button.setUserData(mode);
        button.setText(null);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(58);
        button.setPrefHeight(58);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().add("resumen-studio-side-option");

        HBox cardContent = new HBox(12);
        cardContent.setAlignment(Pos.CENTER_LEFT);
        cardContent.getStyleClass().add("resumen-studio-side-content");

        Label icon = new Label(mode.icon);
        icon.getStyleClass().add("resumen-studio-emoji");

        Label text = new Label(tr(mode.titleKey));
        text.getStyleClass().add("resumen-studio-text");
        text.setWrapText(true);
        HBox.setHgrow(text, Priority.ALWAYS);

        cardContent.getChildren().addAll(icon, text);
        button.setGraphic(cardContent);

        container.getChildren().add(button);

        if (group.getSelectedToggle() == null) {
            button.setSelected(true);
        }
    }

    private void cargarDocumentosParaResumen(VBox documentsList, int idAsignatura) {
        documentsList.getChildren().clear();

        File carpeta = new File("documentos/" + idAsignatura);

        if (!carpeta.exists() || !carpeta.isDirectory()) {
            Label empty = new Label(tr("subjects.ai.sources.empty"));
            empty.getStyleClass().add("subject-subtitle");
            documentsList.getChildren().add(empty);
            return;
        }

        File[] archivos = carpeta.listFiles();

        if (archivos == null || archivos.length == 0) {
            Label empty = new Label(tr("subjects.ai.sources.empty"));
            empty.getStyleClass().add("subject-subtitle");
            documentsList.getChildren().add(empty);
            return;
        }

        boolean added = false;

        for (File archivo : archivos) {
            if (archivo.isFile()) {
                String nombre = archivo.getName().toLowerCase();

                if (nombre.endsWith(".pdf") || nombre.endsWith(".txt")) {
                    CheckBox checkBox = new CheckBox(archivo.getName());
                    checkBox.getStyleClass().add("subject-check-black");
                    documentsList.getChildren().add(checkBox);
                    added = true;
                }
            }
        }

        if (!added) {
            Label empty = new Label(tr("subjects.ai.sources.empty"));
            empty.getStyleClass().add("subject-subtitle");
            documentsList.getChildren().add(empty);
        }
    }

    private List<String> getSelectedDocumentNames(VBox documentsList) {
        List<String> selected = new ArrayList<>();

        for (Node node : documentsList.getChildren()) {
            if (node instanceof CheckBox cb && cb.isSelected()) {
                selected.add(cb.getText());
            }
        }

        return selected;
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(tr("app.info"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType(tr("common.accept"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);

        alert.showAndWait();
    }

    private String cleanError(Throwable error) {
        if (error == null
                || error.getMessage() == null
                || error.getMessage().isBlank()) {
            return "";
        }

        String message = error.getMessage();

        if (message.length() > 1200) {
            return message.substring(0, 1200) + "...";
        }

        return message;
    }

    private String tr(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }

        if (resources == null) {
            try {
                resources = ResourceBundle.getBundle(
                        "com.example.takeanote.i18n.messages",
                        LanguageManager.getLocale()
                );
            } catch (Exception e) {
                return key;
            }
        }

        if (!resources.containsKey(key)) {
            return key;
        }

        return resources.getString(key);
    }

    private String trf(String key, Object... args) {
        String pattern = tr(key);

        if (pattern == null || pattern.isBlank()) {
            return "";
        }

        try {
            if (pattern.contains("%s") || pattern.contains("%d")) {
                return String.format(LanguageManager.getLocale(), pattern, args);
            }

            return MessageFormat.format(pattern, args);

        } catch (Exception e) {
            return pattern;
        }
    }
    private String getTaskChipClass(String estado) {
        if (estado == null) {
            return "subject-task-chip-purple";
        }

        if ("Completada".equalsIgnoreCase(estado)) {
            return "subject-task-chip-green";
        }

        if ("En progreso".equalsIgnoreCase(estado)) {
            return "subject-task-chip-blue";
        }

        if ("Pendiente".equalsIgnoreCase(estado)) {
            return "subject-task-chip-orange";
        }

        if ("Por hacer".equalsIgnoreCase(estado)) {
            return "subject-task-chip-orange";
        }

        return "subject-task-chip-purple";
    }

    public void abrirAsignaturaPorId(int idAsignatura) {
        Integer idUsuarioActual = getIdUsuarioActual();

        if (idUsuarioActual == null) {
            return;
        }

        List<Asignatura> asignaturas = asignaturaDAO.obtenerAsignaturas(idUsuarioActual);

        for (Asignatura asignatura : asignaturas) {
            if (asignatura.getId() == idAsignatura) {
                showSubjectContent(asignatura);
                return;
            }
        }

        showInfo("No se encontró la asignatura seleccionada.");
    }

    private void aplicarCssAsignatura(Scene scene) {
        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/asig.css")
                    .toExternalForm();

            scene.getStylesheets().clear();
            scene.getStylesheets().add(css);

            String themeClass = ThemeManager.getTheme();

            if (scene.getRoot() != null && themeClass != null && !themeClass.isBlank()) {
                scene.getRoot().getStyleClass().removeAll(
                        ThemeManager.THEME_NIGHT_STUDY,
                        ThemeManager.THEME_SUNSET_DESK,
                        ThemeManager.THEME_COZY_LIBRARY,
                        "theme-classic-pastel",
                        "theme-soft-academic"
                );

                if (!scene.getRoot().getStyleClass().contains(themeClass)) {
                    scene.getRoot().getStyleClass().add(themeClass);
                }
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
    private void aplicarEstiloDialog(Alert alert) {
        aplicarEstiloDialogBase(alert);
    }

    private void aplicarEstiloDialogBase(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/asig.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception e) {
            e.printStackTrace();
        }

        dialog.setGraphic(null);
        pane.setGraphic(null);

        if (!pane.getStyleClass().contains("dialog-pane-custom")) {
            pane.getStyleClass().add("dialog-pane-custom");
        }

        String themeClass = ThemeManager.getTheme();

        pane.getStyleClass().removeAll(
                ThemeManager.THEME_NIGHT_STUDY,
                ThemeManager.THEME_SUNSET_DESK,
                ThemeManager.THEME_COZY_LIBRARY,
                "theme-classic-pastel",
                "theme-soft-academic"
        );

        if (themeClass != null && !themeClass.isBlank() && !pane.getStyleClass().contains(themeClass)) {
            pane.getStyleClass().add(themeClass);
        }

        for (ButtonType buttonType : pane.getButtonTypes()) {
            Node node = pane.lookupButton(buttonType);

            if (node instanceof Button button) {
                button.getStyleClass().removeAll(
                        "subject-dialog-primary-button",
                        "subject-dialog-secondary-button",
                        "subject-dialog-danger-button"
                );

                if (buttonType.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    button.getStyleClass().add("subject-dialog-secondary-button");
                } else if (buttonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                    button.getStyleClass().add("subject-dialog-primary-button");
                } else {
                    button.getStyleClass().add("subject-dialog-secondary-button");
                }
            }
        }
    }

    private void copiarTemaActual(Region target) {
        if (rootPane == null || rootPane.getScene() == null || rootPane.getScene().getRoot() == null) {
            return;
        }

        for (String styleClass : rootPane.getScene().getRoot().getStyleClass()) {
            if (styleClass.startsWith("theme-") && !target.getStyleClass().contains(styleClass)) {
                target.getStyleClass().add(styleClass);
            }
        }
    }
}