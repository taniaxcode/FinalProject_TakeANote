package com.example.takeanote.controller.calculadora;

import com.example.takeanote.Session;
import com.example.takeanote.dao.AsignaturaDAO;
import com.example.takeanote.dao.CalculadoraDAO;
import com.example.takeanote.model.NotaRA;
import com.example.takeanote.model.asignatura.Asignatura;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.text.Font;
import org.kordamp.ikonli.javafx.FontIcon;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class CalculadoraController {

    @FXML private ResourceBundle resources;

    @FXML private FlowPane contenedorBotones;
    @FXML private Label calculatorStatusLabel;

    @FXML private Label calculatorTotalLabel;

    @FXML private TableView<NotaRA> tablaNotas;
    @FXML private TableColumn<NotaRA, String> colRA;
    @FXML private TableColumn<NotaRA, Double> colPorcentaje;
    @FXML private TableColumn<NotaRA, Double> colNota;
    @FXML private TableColumn<NotaRA, Double> colTotal;
    @FXML private TableColumn<NotaRA, Void> colAcciones;


    @FXML private TextField pantallaCalc;

    private final CalculadoraDAO calcDAO = new CalculadoraDAO();
    private final AsignaturaDAO asigDAO = new AsignaturaDAO();

    private int idAsignaturaActual = -1;
    private String nombreAsignaturaActual = "";

    private double valorAcumulado = 0;
    private String operadorPendiente = "";
    private boolean nuevoNumero = true;

    @FXML
    public void initialize() {
        if (resources == null) {
            resources = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );
        }

        configurarTabla();
        cargarBotoneraAsignaturas();
    }

    private void configurarTabla() {
        colRA.setCellValueFactory(cellData -> cellData.getValue().raProperty());
        colPorcentaje.setCellValueFactory(cellData -> cellData.getValue().porcentajeProperty().asObject());
        colNota.setCellValueFactory(cellData -> cellData.getValue().notaProperty().asObject());
        colTotal.setCellValueFactory(cellData -> cellData.getValue().totalProperty().asObject());

        tablaNotas.setPlaceholder(new Label(tr("calculator.placeholder.selectSubject")));

        configurarColumnaAcciones();
    }
    private void configurarColumnaAcciones() {
        if (colAcciones == null) {
            return;
        }

        colAcciones.setText("");
        colAcciones.setSortable(false);
        colAcciones.setReorderable(false);
        colAcciones.setPrefWidth(110);
        colAcciones.setMinWidth(110);
        colAcciones.setMaxWidth(110);
        colAcciones.getStyleClass().add("calculator-actions-column");

        colAcciones.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }

                NotaRA nota = getTableView().getItems().get(getIndex());

                FontIcon editIcon = new FontIcon("mdi2p-pencil-outline");
                editIcon.getStyleClass().add("calculator-action-edit-icon");

                Button editBtn = new Button();
                editBtn.setGraphic(editIcon);
                editBtn.setTooltip(new Tooltip(tr("common.edit")));
                editBtn.setFocusTraversable(false);
                editBtn.getStyleClass().addAll(
                        "calculator-action-button",
                        "calculator-action-edit-button"
                );
                editBtn.setOnAction(event -> {
                    event.consume();
                    abrirFormularioRA(nota);
                });

                FontIcon deleteIcon = new FontIcon("mdi2d-delete-outline");
                deleteIcon.getStyleClass().add("calculator-action-delete-icon");

                Button deleteBtn = new Button();
                deleteBtn.setGraphic(deleteIcon);
                deleteBtn.setTooltip(new Tooltip(tr("common.delete")));
                deleteBtn.setFocusTraversable(false);
                deleteBtn.getStyleClass().addAll(
                        "calculator-action-button",
                        "calculator-action-delete-button"
                );
                deleteBtn.setOnAction(event -> {
                    event.consume();
                    confirmarEliminarRA(nota);
                });

                HBox box = new HBox(8, editBtn, deleteBtn);
                box.setAlignment(Pos.CENTER);
                box.getStyleClass().add("calculator-action-cell");

                setAlignment(Pos.CENTER);
                setGraphic(box);
            }
        });
    }

    private void abrirDialogEditarRA(NotaRA nota) {
        if (nota == null) {
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual <= 0) {
            setStatus(tr("calculator.error.noActiveSession"));
            return;
        }

        if (idAsignaturaActual <= 0) {
            setStatus(tr("calculator.error.selectSubjectFirst"));
            return;
        }

        Dialog<RaFormData> dialog = new Dialog<>();
        dialog.setTitle(tr("calculator.editRa.dialog.title"));
        dialog.setHeaderText(tr("calculator.editRa.dialog.header"));
        dialog.setGraphic(null);

        ButtonType updateButtonType = new ButtonType(
                tr("common.update"),
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelButtonType = new ButtonType(
                tr("common.cancel"),
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        dialog.getDialogPane().getButtonTypes().setAll(updateButtonType, cancelButtonType);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new javafx.geometry.Insets(16));

        TextField raField = new TextField();
        raField.setPromptText(tr("calculator.addRa.dialog.raPrompt"));
        raField.setText(nota.getRa());

        TextField porcentajeField = new TextField();
        porcentajeField.setPromptText("20");
        porcentajeField.setText(String.valueOf(nota.getPorcentaje()));

        TextField notaField = new TextField();
        notaField.setPromptText("7.5");
        notaField.setText(String.valueOf(nota.getNota()));

        form.add(new Label(tr("calculator.addRa.dialog.ra")), 0, 0);
        form.add(raField, 1, 0);

        form.add(new Label(tr("calculator.addRa.dialog.percentage")), 0, 1);
        form.add(porcentajeField, 1, 1);

        form.add(new Label(tr("calculator.addRa.dialog.grade")), 0, 2);
        form.add(notaField, 1, 2);

        dialog.getDialogPane().setContent(form);

        Node updateButton = dialog.getDialogPane().lookupButton(updateButtonType);
        updateButton.setDisable(raField.getText() == null || raField.getText().trim().isEmpty());

        raField.textProperty().addListener((obs, oldValue, newValue) ->
                updateButton.setDisable(newValue == null || newValue.trim().isEmpty())
        );

        aplicarEstiloDialog(dialog);

        dialog.setResultConverter(button -> {
            if (button != updateButtonType) {
                return null;
            }

            String ra = raField.getText() == null ? "" : raField.getText().trim();
            double porcentaje = parseDoubleFlexible(porcentajeField.getText());
            double notaValor = parseDoubleFlexible(notaField.getText());

            return new RaFormData(ra, porcentaje, notaValor);
        });

        dialog.showAndWait().ifPresent(data -> {
            double total = data.porcentaje() * data.nota() / 100.0;

            boolean actualizado = calcDAO.actualizarRA(
                    nota.getId(),
                    idAsignaturaActual,
                    idUsuarioActual,
                    data.ra(),
                    data.porcentaje(),
                    data.nota(),
                    total
            );

            if (!actualizado) {
                setStatus(tr("calculator.error.updateRaFailed"));
                return;
            }

            recargarNotasAsignatura();
            setStatus(tr("calculator.status.raUpdated"));
        });
    }
    private void cargarBotoneraAsignaturas() {
        if (contenedorBotones == null) {
            return;
        }

        contenedorBotones.getChildren().clear();

        int idUsuario = obtenerIdUsuarioActual();

        if (idUsuario <= 0) {
            setStatus(tr("calculator.error.noActiveSession"));

            if (tablaNotas != null) {
                tablaNotas.setPlaceholder(new Label(tr("calculator.error.noActiveSession")));
            }

            return;
        }

        List<Asignatura> asignaturas = asigDAO.obtenerAsignaturas(idUsuario);

        if (asignaturas == null || asignaturas.isEmpty()) {
            setStatus(tr("calculator.noSubjects"));

            if (tablaNotas != null) {
                tablaNotas.setPlaceholder(new Label(tr("calculator.noSubjects")));
            }

            actualizarResultadoTotal();
            return;
        }

        for (Asignatura asignatura : asignaturas) {
            Button btn = new Button(asignatura.getNombre());
            btn.getStyleClass().add("calculator-subject-chip");
            btn.setFocusTraversable(false);

            btn.setOnAction(e -> seleccionarAsignatura(asignatura, btn));

            contenedorBotones.getChildren().add(btn);
        }

        setStatus(tr("calculator.selectSubject"));
        actualizarResultadoTotal();
    }

    private int obtenerIdUsuarioActual() {
        Integer idDesdeSessionManager = SessionManager.getUsuarioId();

        if (idDesdeSessionManager != null && idDesdeSessionManager > 0) {
            return idDesdeSessionManager;
        }

        if (Session.isLoggedIn() && Session.getUser() != null) {
            try {
                return Math.toIntExact(Session.getUser().getId());
            } catch (Exception ignored) {
                return -1;
            }
        }

        return -1;
    }

    private void seleccionarAsignatura(Asignatura asignatura, Button selectedButton) {
        if (asignatura == null) {
            return;
        }

        idAsignaturaActual = asignatura.getId();
        nombreAsignaturaActual = asignatura.getNombre();

        marcarBotonActivo(selectedButton);

        int idUsuarioActual = obtenerIdUsuarioActual();

        ObservableList<NotaRA> notas = calcDAO.obtenerNotasPorAsignatura(
                idAsignaturaActual,
                idUsuarioActual
        );

        tablaNotas.setItems(notas);
        actualizarResultadoTotal();

        if (notas == null || notas.isEmpty()) {
            tablaNotas.setPlaceholder(new Label(tr("calculator.placeholder.noRa")));
            setStatus(trf("calculator.status.noRaForSubject", asignatura.getNombre()));
        } else {
            setStatus(trf("calculator.status.loadedSubject", asignatura.getNombre()));
        }
    }
    private void marcarBotonActivo(Button selectedButton) {
        if (contenedorBotones == null) {
            return;
        }

        for (Node node : contenedorBotones.getChildren()) {
            node.getStyleClass().remove("active");
            node.getStyleClass().remove("calculator-subject-chip-active");
        }

        if (selectedButton != null && !selectedButton.getStyleClass().contains("active")) {
            selectedButton.getStyleClass().add("active");
        }
    }

    private void recargarNotasAsignatura() {
        if (tablaNotas == null || idAsignaturaActual <= 0) {
            actualizarResultadoTotal();
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual <= 0) {
            setStatus(tr("calculator.error.noActiveSession"));
            actualizarResultadoTotal();
            return;
        }

        ObservableList<NotaRA> notas = calcDAO.obtenerNotasPorAsignatura(
                idAsignaturaActual,
                idUsuarioActual
        );

        tablaNotas.setItems(notas);
        actualizarResultadoTotal();

        if (notas == null || notas.isEmpty()) {
            tablaNotas.setPlaceholder(new Label(tr("calculator.placeholder.noRa")));
            setStatus(trf("calculator.status.noRaForSubject", nombreAsignaturaActual));
        } else {
            setStatus(trf("calculator.status.loadedSubject", nombreAsignaturaActual));
        }
    }

    private void actualizarResultadoTotal() {
        if (calculatorTotalLabel == null) {
            return;
        }

        double total = 0.0;
        double porcentajeCubierto = 0.0;
        boolean hayRaSuspenso = false;

        if (tablaNotas != null && tablaNotas.getItems() != null) {
            for (NotaRA nota : tablaNotas.getItems()) {
                if (nota == null) {
                    continue;
                }

                double porcentaje = nota.getPorcentaje();
                double notaExamen = nota.getNota();
                double notaReal = porcentaje * notaExamen / 100.0;

                total += notaReal;
                porcentajeCubierto += porcentaje;

                if (notaExamen < 5.0) {
                    hayRaSuspenso = true;
                }
            }
        }

        double resultadoFinal = total;

        if (hayRaSuspenso && resultadoFinal >= 5.0) {
            resultadoFinal = 4.0;
        }

        calculatorTotalLabel.setText(
                formatearNumero(resultadoFinal) + " / 10  ·  " + formatearNumero(porcentajeCubierto) + "%"
        );
    }    @FXML
    void handleAnadirFila() {
        abrirFormularioRA(null);
    }

    private void abrirFormularioRA(NotaRA notaEditar) {
        boolean modoEdicion = notaEditar != null;

        if (idAsignaturaActual <= 0) {
            setStatus(tr("calculator.error.selectSubjectFirst"));
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual <= 0) {
            setStatus(tr("calculator.error.noActiveSession"));
            return;
        }

        Dialog<RaFormData> dialog = new Dialog<>();
        dialog.setTitle(modoEdicion
                ? tr("calculator.editRa.dialog.title")
                : tr("calculator.addRa.dialog.title")
        );

        dialog.setHeaderText(modoEdicion
                ? tr("calculator.editRa.dialog.header")
                : tr("calculator.addRa.dialog.header")
        );

        ButtonType saveButtonType = new ButtonType(
                modoEdicion
                        ? tr("common.update")
                        : tr("calculator.addRa.dialog.save"),
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelButtonType = new ButtonType(
                tr("common.cancel"),
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new javafx.geometry.Insets(16));

        TextField raField = new TextField();
        raField.setPromptText(tr("calculator.addRa.dialog.raPrompt"));

        TextField porcentajeField = new TextField();
        porcentajeField.setPromptText("20");

        TextField notaField = new TextField();
        notaField.setPromptText("7.5");

        if (modoEdicion) {
            raField.setText(notaEditar.getRa());
            porcentajeField.setText(String.valueOf(notaEditar.getPorcentaje()));
            notaField.setText(String.valueOf(notaEditar.getNota()));
        }

        form.add(new Label(tr("calculator.addRa.dialog.ra")), 0, 0);
        form.add(raField, 1, 0);

        form.add(new Label(tr("calculator.addRa.dialog.percentage")), 0, 1);
        form.add(porcentajeField, 1, 1);

        form.add(new Label(tr("calculator.addRa.dialog.grade")), 0, 2);
        form.add(notaField, 1, 2);

        dialog.getDialogPane().setContent(form);

        aplicarEstiloDialog(dialog);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.setDisable(!camposRAValidos(raField, porcentajeField, notaField));

        raField.textProperty().addListener((obs, oldValue, newValue) ->
                saveButton.setDisable(!camposRAValidos(raField, porcentajeField, notaField))
        );

        porcentajeField.textProperty().addListener((obs, oldValue, newValue) ->
                saveButton.setDisable(!camposRAValidos(raField, porcentajeField, notaField))
        );

        notaField.textProperty().addListener((obs, oldValue, newValue) ->
                saveButton.setDisable(!camposRAValidos(raField, porcentajeField, notaField))
        );

        dialog.setResultConverter(button -> {
            if (button != saveButtonType) {
                return null;
            }

            String ra = raField.getText() == null ? "" : raField.getText().trim();
            double porcentaje = parseDoubleFlexible(porcentajeField.getText());
            double nota = parseDoubleFlexible(notaField.getText());

            return new RaFormData(ra, porcentaje, nota);
        });

        dialog.showAndWait().ifPresent(data -> {
            double total = data.porcentaje() * data.nota() / 100.0;

            boolean guardado;

            if (modoEdicion) {
                guardado = calcDAO.
                        actualizarRA(
                        notaEditar.getId(),
                        idAsignaturaActual,
                        idUsuarioActual,
                        data.ra(),
                        data.porcentaje(),
                        data.nota(),
                        total
                );
            } else {
                guardado = calcDAO.insertarNuevoRA(
                        idAsignaturaActual,
                        idUsuarioActual,
                        data.ra(),
                        data.porcentaje(),
                        data.nota(),
                        total
                );
            }

            if (!guardado) {
                setStatus(modoEdicion
                        ? tr("calculator.error.editRaFailed")
                        : tr("calculator.error.addRaFailed")
                );
                return;
            }

            recargarNotasAsignatura();

            setStatus(modoEdicion
                    ? tr("calculator.status.raUpdated")
                    : tr("calculator.status.raAdded")
            );
        });
    }

    private boolean camposRAValidos(TextField raField, TextField porcentajeField, TextField notaField) {
        String ra = raField.getText() == null ? "" : raField.getText().trim();

        if (ra.isBlank()) {
            return false;
        }

        double porcentaje = parseDoubleFlexible(porcentajeField.getText());
        double nota = parseDoubleFlexible(notaField.getText());

        return porcentaje > 0 && porcentaje <= 100 && nota >= 0 && nota <= 10;
    }

    private void confirmarEliminarRA(NotaRA nota) {
        if (nota == null) {
            return;
        }

        int idUsuarioActual = obtenerIdUsuarioActual();

        if (idUsuarioActual <= 0) {
            setStatus(tr("calculator.error.noActiveSession"));
            return;
        }

        if (idAsignaturaActual <= 0) {
            setStatus(tr("calculator.error.selectSubjectFirst"));
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(tr("calculator.deleteRa.title"));
        alert.setHeaderText(tr("calculator.deleteRa.header"));
        alert.setContentText(nota.getRa());
        alert.setGraphic(null);

        ButtonType deleteButton = new ButtonType(
                tr("common.delete"),
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelButton = new ButtonType(
                tr("common.cancel"),
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        alert.getButtonTypes().setAll(deleteButton, cancelButton);

        aplicarEstiloDialog(alert);

        alert.showAndWait().ifPresent(button -> {
            if (button != deleteButton) {
                return;
            }

            boolean eliminado = calcDAO.eliminarRA(
                    nota.getId(),
                    idAsignaturaActual,
                    idUsuarioActual
            );

            if (!eliminado) {
                setStatus(tr("calculator.error.deleteRaFailed"));
                return;
            }

            recargarNotasAsignatura();
            setStatus(tr("calculator.status.raDeleted"));
        });
    }



    @FXML
    void processNum(ActionEvent event) {
        if (nuevoNumero) {
            pantallaCalc.clear();
            nuevoNumero = false;
        }

        String valor = ((Button) event.getSource()).getText();
        pantallaCalc.setText(pantallaCalc.getText() + valor);
    }

    @FXML
    void clearCalc() {
        pantallaCalc.clear();
        valorAcumulado = 0;
        operadorPendiente = "";
        nuevoNumero = true;
    }

    @FXML
    void processOp(ActionEvent event) {
        String operacion = ((Button) event.getSource()).getText();

        if (!"=".equals(operacion)) {
            if (!pantallaCalc.getText().isEmpty()) {
                try {
                    valorAcumulado = Double.parseDouble(pantallaCalc.getText());
                    operadorPendiente = operacion;
                    nuevoNumero = true;
                } catch (NumberFormatException ex) {
                    pantallaCalc.setText("0");
                    nuevoNumero = true;
                }
            }

            return;
        }

        if (operadorPendiente.isEmpty() || pantallaCalc.getText().isEmpty()) {
            return;
        }

        try {
            double segundoValor = Double.parseDouble(pantallaCalc.getText());
            double resultado;

            switch (operadorPendiente) {
                case "+" -> resultado = valorAcumulado + segundoValor;
                case "-" -> resultado = valorAcumulado - segundoValor;
                case "*" -> resultado = valorAcumulado * segundoValor;
                case "/" -> resultado = segundoValor != 0 ? valorAcumulado / segundoValor : 0;
                default -> resultado = segundoValor;
            }

            pantallaCalc.setText(String.valueOf(resultado));
            operadorPendiente = "";
            nuevoNumero = true;

        } catch (NumberFormatException ex) {
            pantallaCalc.setText("0");
            operadorPendiente = "";
            nuevoNumero = true;
        }
    }

    private void setStatus(String message) {
        if (calculatorStatusLabel != null) {
            calculatorStatusLabel.setText(message == null ? "" : message);
        }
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
        return MessageFormat.format(tr(key), args);
    }

    private double parseDoubleFlexible(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0.0;
        }

        try {
            return Double.parseDouble(value.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private String formatearNumero(double value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setDecimalSeparator(',');

        DecimalFormat formatter = new DecimalFormat("#0.00", symbols);
        return formatter.format(value);
    }

    private void aplicarEstiloDialog(Dialog<?> dialog) {
        if (dialog == null || dialog.getDialogPane() == null) {
            return;
        }

        DialogPane pane = dialog.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/calculadora.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception e) {
            e.printStackTrace();
        }

        dialog.setGraphic(null);
        pane.setGraphic(null);

        if (!pane.getStyleClass().contains("calculator-dialog-pane")) {
            pane.getStyleClass().add("calculator-dialog-pane");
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
                        "calculator-dialog-primary-button",
                        "calculator-dialog-secondary-button",
                        "calculator-dialog-danger-button"
                );

                String text = button.getText() == null ? "" : button.getText().trim();

                if (text.equalsIgnoreCase(tr("common.delete"))
                        || text.equalsIgnoreCase("Eliminar")
                        || text.equalsIgnoreCase("Delete")
                        || text.equalsIgnoreCase("Löschen")) {
                    button.getStyleClass().add("calculator-dialog-danger-button");
                } else if (buttonType.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    button.getStyleClass().add("calculator-dialog-secondary-button");
                } else {
                    button.getStyleClass().add("calculator-dialog-primary-button");
                }
            }
        }
    }

    private record RaFormData(String ra, double porcentaje, double nota) {
    }
}