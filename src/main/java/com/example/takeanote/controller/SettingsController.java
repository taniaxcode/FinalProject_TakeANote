package com.example.takeanote.controller;

import com.example.takeanote.Session;
import com.example.takeanote.model.User;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.SettingsService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;

import javafx.stage.Stage;

import java.util.Optional;

import java.text.MessageFormat;
import java.util.ResourceBundle;

public class SettingsController {

    @FXML
    private ComboBox<String> themeComboBox;

    @FXML
    private ComboBox<String> languageComboBox;

    @FXML
    private PasswordField currentPasswordField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    private LayoutController layoutController;
    private final SettingsService settingsService = new SettingsService();
    private ResourceBundle bundle;

    public void setLayoutController(LayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        cargarBundle();
        configurarComboTemas();
        configurarComboIdiomas();
    }

    private void cargarBundle() {
        bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                LanguageManager.getLocale()
        );
    }

    private void configurarComboTemas() {
        if (themeComboBox == null) {
            return;
        }

        themeComboBox.getItems().clear();
        themeComboBox.getItems().addAll(ThemeManager.getDisplayNames());

        String currentTheme = ThemeManager.getTheme();
        themeComboBox.setValue(ThemeManager.getDisplayName(currentTheme));
    }

    private void configurarComboIdiomas() {
        if (languageComboBox == null) {
            return;
        }

        languageComboBox.getItems().clear();
        languageComboBox.getItems().addAll("Español", "English", "Deutsch");

        switch (LanguageManager.getLanguage()) {
            case LanguageManager.LANG_EN -> languageComboBox.setValue("English");
            case LanguageManager.LANG_DE -> languageComboBox.setValue("Deutsch");
            default -> languageComboBox.setValue("Español");
        }
    }

    @FXML
    private void handleApplyTheme() {
        if (themeComboBox == null) {
            return;
        }

        String selected = themeComboBox.getValue();

        if (selected == null || selected.isBlank()) {
            return;
        }

        String selectedTheme = ThemeManager.fromDisplayName(selected);
        ThemeManager.setTheme(selectedTheme);

        if (layoutController != null) {
            layoutController.applyTheme(selectedTheme);
            return;
        }

        aplicarTemaDesdeVistaActual(selectedTheme);
    }

    private void aplicarTemaDesdeVistaActual(String selectedTheme) {
        if (themeComboBox == null || themeComboBox.getScene() == null) {
            return;
        }

        Scene scene = themeComboBox.getScene();

        if (scene.getRoot() != null) {
            ThemeManager.applyTheme(scene.getRoot(), selectedTheme);
        }
    }

    @FXML
    private void handleApplyLanguage() {
        if (languageComboBox == null) {
            return;
        }

        String selectedLanguage = languageComboBox.getValue();

        if (selectedLanguage == null || selectedLanguage.isBlank()) {
            return;
        }

        switch (selectedLanguage) {
            case "English" -> LanguageManager.setLanguage(LanguageManager.LANG_EN);
            case "Deutsch" -> LanguageManager.setLanguage(LanguageManager.LANG_DE);
            default -> LanguageManager.setLanguage(LanguageManager.LANG_ES);
        }

        if (layoutController != null) {
            layoutController.reloadCurrentView();
        }
    }

    @FXML
    private void handleChangePassword() {
        try {
            String currentPassword = getPasswordText(currentPasswordField);
            String newPassword = getPasswordText(newPasswordField);
            String confirmPassword = getPasswordText(confirmPasswordField);

            if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
                mostrarError(bundle.getString("settings.error.fillAllFields"));
                return;
            }

            if (newPassword.length() < 4) {
                mostrarError(bundle.getString("settings.error.shortPassword"));
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                mostrarError(bundle.getString("settings.error.passwordMismatch"));
                return;
            }

            if (currentPassword.equals(newPassword)) {
                mostrarError(bundle.getString("settings.error.samePassword"));
                return;
            }

            User currentUser = Session.getUser();

            if (currentUser == null) {
                mostrarError(bundle.getString("settings.error.noSession"));
                return;
            }

            boolean cambiada = settingsService.cambiarPassword(
                    currentUser.getId(),
                    currentPassword,
                    newPassword
            );

            if (!cambiada) {
                mostrarError(bundle.getString("settings.error.changePasswordFailed"));
                return;
            }

            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();

            mostrarInfo(bundle.getString("settings.success.passwordChanged"));

        } catch (Exception e) {
            e.printStackTrace();

            mostrarError(
                    MessageFormat.format(
                            bundle.getString("settings.error.changePasswordGeneric"),
                            e.getMessage()
                    )
            );
        }
    }
    private String getPasswordText(PasswordField field) {
        if (field == null || field.getText() == null) {
            return "";
        }

        return field.getText().trim();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Información");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);

        DialogPane pane = alert.getDialogPane();
        Button aceptarButton = (Button) pane.lookupButton(aceptarBtn);

        if (aceptarButton != null) {
            aceptarButton.getStyleClass().add("settings-dialog-primary-button");
        }

        alert.showAndWait();
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);

        DialogPane pane = alert.getDialogPane();
        Button aceptarButton = (Button) pane.lookupButton(aceptarBtn);

        if (aceptarButton != null) {
            aceptarButton.getStyleClass().add("settings-dialog-primary-button");
        }

        alert.showAndWait();
    }

    @FXML
    private void handleDeleteCurrentUser() {
        try {
            User currentUser = Session.getUser();

            if (currentUser == null) {
                mostrarError(bundle.getString("settings.error.noSession"));
                return;
            }

            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle(bundle.getString("settings.deleteUser.title"));
            confirmAlert.setHeaderText(bundle.getString("settings.deleteUser.header"));
            confirmAlert.setContentText(bundle.getString("settings.deleteUser.content"));
            confirmAlert.setGraphic(null);

            aplicarEstiloDialog(confirmAlert);

            Optional<ButtonType> confirmResult = confirmAlert.showAndWait();

            if (confirmResult.isEmpty() || confirmResult.get() != ButtonType.OK) {
                return;
            }

            TextInputDialog confirmTextDialog = new TextInputDialog();
            confirmTextDialog.setTitle(bundle.getString("settings.deleteUser.secondTitle"));
            confirmTextDialog.setHeaderText(bundle.getString("settings.deleteUser.secondHeader"));
            confirmTextDialog.setContentText(bundle.getString("settings.deleteUser.secondContent"));
            confirmTextDialog.setGraphic(null);

            aplicarEstiloDialog(confirmTextDialog);

            Optional<String> typedText = confirmTextDialog.showAndWait();

            if (typedText.isEmpty()) {
                return;
            }

            String expectedText = bundle.getString("settings.deleteUser.confirmWord");
            String userText = typedText.get() == null ? "" : typedText.get().trim();

            if (!expectedText.equalsIgnoreCase(userText)) {
                mostrarError(bundle.getString("settings.deleteUser.confirmWordError"));
                return;
            }

            boolean eliminado = settingsService.eliminarUsuario(currentUser.getId());

            if (!eliminado) {
                mostrarError(bundle.getString("settings.deleteUser.error"));
                return;
            }

            Session.clear();
            Session.clearSession();
            SessionManager.cerrarSesion();

            mostrarInfo(bundle.getString("settings.deleteUser.success"));

            cerrarVentanaActual();
            return;

        } catch (Exception e) {
            e.printStackTrace();

            mostrarError(
                    MessageFormat.format(
                            bundle.getString("settings.deleteUser.genericError"),
                            e.getMessage()
                    )
            );
        }
    }

    private void cerrarVentanaActual() {
        if (currentPasswordField == null || currentPasswordField.getScene() == null) {
            return;
        }

        Stage stage = (Stage) currentPasswordField.getScene().getWindow();

        if (stage != null) {
            stage.close();
        }
    }

    private void aplicarEstiloDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();

        try {
            String css = getClass()
                    .getResource("/com/example/takeanote/views/css/settings.css")
                    .toExternalForm();

            pane.getStylesheets().clear();
            pane.getStylesheets().add(css);

        } catch (Exception e) {
            e.printStackTrace();
        }

        dialog.setGraphic(null);
        pane.setGraphic(null);

        if (!pane.getStyleClass().contains("settings-dialog-pane")) {
            pane.getStyleClass().add("settings-dialog-pane");
        }

        copiarTemaActualAlDialog(pane);
        aplicarEstiloABotonesDialog(pane);
    }

    private void copiarTemaActualAlDialog(DialogPane pane) {
        Scene scene = obtenerEscenaActual();

        if (scene == null || scene.getRoot() == null) {
            return;
        }

        for (String styleClass : scene.getRoot().getStyleClass()) {
            if (styleClass.startsWith("theme-") && !pane.getStyleClass().contains(styleClass)) {
                pane.getStyleClass().add(styleClass);
            }
        }
    }

    private Scene obtenerEscenaActual() {
        if (currentPasswordField != null && currentPasswordField.getScene() != null) {
            return currentPasswordField.getScene();
        }

        if (themeComboBox != null && themeComboBox.getScene() != null) {
            return themeComboBox.getScene();
        }

        if (languageComboBox != null && languageComboBox.getScene() != null) {
            return languageComboBox.getScene();
        }

        return null;
    }

    private void aplicarEstiloABotonesDialog(DialogPane pane) {
        for (ButtonType buttonType : pane.getButtonTypes()) {
            Button button = (Button) pane.lookupButton(buttonType);

            if (button == null) {
                continue;
            }

            button.getStyleClass().removeAll(
                    "settings-dialog-primary-button",
                    "settings-dialog-secondary-button",
                    "settings-dialog-danger-button"
            );

            if (buttonType.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                button.getStyleClass().add("settings-dialog-secondary-button");
            } else if (buttonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                button.getStyleClass().add("settings-dialog-primary-button");
            } else {
                button.getStyleClass().add("settings-dialog-secondary-button");
            }
        }
    }
}