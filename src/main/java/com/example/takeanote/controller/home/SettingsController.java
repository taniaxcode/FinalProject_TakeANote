package com.example.takeanote.controller.home;

import com.example.takeanote.Session;
import com.example.takeanote.controller.LayoutController;
import com.example.takeanote.model.User;
import com.example.takeanote.service.SettingsService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ResourceBundle;

public class SettingsController {

    @FXML private ComboBox<String> themeComboBox;
    @FXML private ComboBox<String> languageComboBox;

    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private ScrollPane settingsScroll;

    private LayoutController layoutController;
    private final SettingsService settingsService = new SettingsService();

    private ResourceBundle bundle;

    public void setLayoutController(LayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        cargarBundle();
        configurarTemas();
        configurarIdiomas();
    }

    private void cargarBundle() {
        try {
            bundle = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );
        } catch (Exception e) {
            bundle = null;
        }
    }

    private void configurarTemas() {
        if (themeComboBox == null) {
            return;
        }

        themeComboBox.getItems().setAll(
                "Night Study",
                "Sunset Desk",
                "Cozy Library"
        );

        String currentTheme = ThemeManager.getTheme();

        switch (currentTheme) {
            case ThemeManager.THEME_NIGHT_STUDY -> themeComboBox.setValue("Night Study");
            case ThemeManager.THEME_COZY_LIBRARY -> themeComboBox.setValue("Cozy Library");
            default -> themeComboBox.setValue("Sunset Desk");
        }
    }

    private void configurarIdiomas() {
        if (languageComboBox == null) {
            return;
        }

        languageComboBox.getItems().setAll("Español", "English");

        try {
            String language = LanguageManager.getLocale().getLanguage();

            if ("en".equalsIgnoreCase(language)) {
                languageComboBox.setValue("English");
            } else {
                languageComboBox.setValue("Español");
            }

        } catch (Exception e) {
            languageComboBox.setValue("Español");
        }
    }

    @FXML
    private void handleApplyTheme() {
        if (layoutController == null) {
            mostrarError(t("settings.alert.errorTitle", "Error"),
                    "No se pudo aplicar el tema porque la navegación principal no está disponible.");
            return;
        }

        String selected = themeComboBox.getValue();

        if (selected == null || selected.isBlank()) {
            return;
        }

        switch (selected) {
            case "Night Study" -> layoutController.applyTheme(ThemeManager.THEME_NIGHT_STUDY);
            case "Sunset Desk" -> layoutController.applyTheme(ThemeManager.THEME_SUNSET_DESK);
            case "Cozy Library" -> layoutController.applyTheme(ThemeManager.THEME_COZY_LIBRARY);
            default -> mostrarError(t("settings.alert.errorTitle", "Error"),
                    "El tema seleccionado no es válido.");
        }
    }

    @FXML
    private void handleApplyLanguage() {
        String selectedLanguage = languageComboBox == null ? null : languageComboBox.getValue();

        if (selectedLanguage == null || selectedLanguage.isBlank()) {
            return;
        }

        mostrarInfo(
                t("settings.alert.infoTitle", "Información"),
                "Idioma seleccionado: " + selectedLanguage
        );
    }

    @FXML
    private void handleChangePassword() {
        try {
            String currentPassword = currentPasswordField.getText() != null
                    ? currentPasswordField.getText().trim()
                    : "";

            String newPassword = newPasswordField.getText() != null
                    ? newPasswordField.getText().trim()
                    : "";

            String confirmPassword = confirmPasswordField.getText() != null
                    ? confirmPasswordField.getText().trim()
                    : "";

            if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.error.fillAllFields", "Completa todos los campos.")
                );
                return;
            }

            if (newPassword.length() < 8) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.error.shortPassword", "La nueva contraseña debe tener al menos 8 caracteres.")
                );
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.error.passwordMismatch", "Las contraseñas no coinciden.")
                );
                return;
            }

            User currentUser = Session.getUser();

            if (currentUser == null) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.error.noSession", "No hay ninguna sesión activa.")
                );
                return;
            }

            boolean cambiada = settingsService.cambiarPassword(
                    currentUser.getId(),
                    currentPassword,
                    newPassword
            );

            if (!cambiada) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.error.changePasswordFailed", "La contraseña actual no es correcta o no se pudo actualizar.")
                );
                return;
            }

            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();

            mostrarInfo(
                    t("settings.alert.infoTitle", "Información"),
                    t("settings.success.passwordChanged", "Contraseña cambiada correctamente.")
            );

        } catch (Exception e) {
            e.printStackTrace();

            mostrarError(
                    t("settings.alert.errorTitle", "Error"),
                    t("settings.error.changePasswordGeneric", "Error al cambiar la contraseña: ") + e.getMessage()
            );
        }
    }

    @FXML
    private void handleDeleteCurrentUser() {
        User currentUser = Session.getUser();

        if (currentUser == null) {
            mostrarError(
                    t("settings.alert.errorTitle", "Error"),
                    t("settings.error.noSession", "No hay ninguna sesión activa.")
            );
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle(t("settings.deleteUser.title", "Eliminar cuenta"));
        confirmacion.setHeaderText(t("settings.deleteUser.confirmHeader", "¿Seguro que quieres eliminar tu cuenta?"));
        confirmacion.setContentText(t("settings.deleteUser.confirmContent", "Esta acción eliminará tu usuario y no se puede deshacer."));
        confirmacion.setGraphic(null);

        ButtonType cancelarBtn = new ButtonType(t("common.cancel", "Cancelar"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType eliminarBtn = new ButtonType(t("common.delete", "Eliminar"), ButtonBar.ButtonData.OK_DONE);

        confirmacion.getButtonTypes().setAll(cancelarBtn, eliminarBtn);

        aplicarEstiloDialog(confirmacion);
        aplicarBotonPeligro(confirmacion.getDialogPane(), eliminarBtn);

        confirmacion.showAndWait().ifPresent(response -> {
            if (response != eliminarBtn) {
                return;
            }

            pedirConfirmacionFinalEliminarCuenta(currentUser);
        });
    }

    private void pedirConfirmacionFinalEliminarCuenta(User currentUser) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(t("settings.deleteUser.finalTitle", "Confirmación final"));
        dialog.setHeaderText(t("settings.deleteUser.finalHeader", "Escribe ELIMINAR para confirmar"));
        dialog.setContentText(t("settings.deleteUser.finalContent", "Confirmación:"));
        dialog.setGraphic(null);

        ButtonType cancelarBtn = new ButtonType(t("common.cancel", "Cancelar"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType aceptarBtn = new ButtonType(t("common.accept", "Aceptar"), ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().setAll(cancelarBtn, aceptarBtn);

        aplicarEstiloDialog(dialog);

        dialog.showAndWait().ifPresent(texto -> {
            if (texto == null || !texto.trim().equalsIgnoreCase("ELIMINAR")) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.deleteUser.wrongConfirmation", "Confirmación incorrecta. La cuenta no se ha eliminado.")
                );
                return;
            }

            eliminarCuentaActual(currentUser);
        });
    }

    private void eliminarCuentaActual(User currentUser) {
        try {
            boolean eliminada = ejecutarBorradoUsuarioEnServicio(currentUser.getId());

            if (!eliminada) {
                mostrarError(
                        t("settings.alert.errorTitle", "Error"),
                        t("settings.deleteUser.error", "No se pudo eliminar la cuenta.")
                );
                return;
            }

            limpiarSesionLocal();

            mostrarInfo(
                    t("settings.alert.infoTitle", "Información"),
                    t("settings.deleteUser.success", "Tu cuenta se ha eliminado correctamente.")
            );

            volverALogin();

        } catch (Exception e) {
            e.printStackTrace();

            mostrarError(
                    t("settings.alert.errorTitle", "Error"),
                    t("settings.deleteUser.error", "No se pudo eliminar la cuenta.") + "\n" + e.getMessage()
            );
        }
    }

    private boolean ejecutarBorradoUsuarioEnServicio(long idUsuario) throws Exception {
        String[] posiblesMetodos = {
                "eliminarUsuario",
                "eliminarCuenta",
                "eliminarCuentaUsuario",
                "eliminarUsuarioActual",
                "borrarUsuario",
                "borrarCuenta",
                "deleteUser",
                "deleteAccount"
        };

        for (String nombreMetodo : posiblesMetodos) {
            Boolean resultado = intentarEjecutarMetodoBorrado(nombreMetodo, idUsuario);

            if (resultado != null) {
                return resultado;
            }
        }

        throw new NoSuchMethodException(
                "No se encontró en SettingsService un método para eliminar usuario. " +
                        "Crea uno llamado eliminarUsuario(long idUsuario) o adapta el nombre en SettingsController."
        );
    }

    private Boolean intentarEjecutarMetodoBorrado(String nombreMetodo, long idUsuario) throws Exception {
        Class<?> serviceClass = settingsService.getClass();

        Class<?>[] tiposLong = {long.class};
        Class<?>[] tiposLongObjeto = {Long.class};
        Class<?>[] tiposInt = {int.class};
        Class<?>[] tiposInteger = {Integer.class};
        Class<?>[] sinParametros = {};

        Object[][] intentos = {
                {tiposLong, new Object[]{idUsuario}},
                {tiposLongObjeto, new Object[]{idUsuario}},
                {tiposInt, new Object[]{(int) idUsuario}},
                {tiposInteger, new Object[]{(int) idUsuario}},
                {sinParametros, new Object[]{}}
        };

        for (Object[] intento : intentos) {
            Class<?>[] parameterTypes = (Class<?>[]) intento[0];
            Object[] args = (Object[]) intento[1];

            try {
                Method metodo = serviceClass.getMethod(nombreMetodo, parameterTypes);
                Object resultado = metodo.invoke(settingsService, args);
                return interpretarResultadoBorrado(resultado);

            } catch (NoSuchMethodException ignored) {
                // Probamos con otra firma.
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();

                if (cause instanceof Exception exception) {
                    throw exception;
                }

                throw new RuntimeException(cause);
            }
        }

        return null;
    }

    private boolean interpretarResultadoBorrado(Object resultado) {
        if (resultado == null) {
            return true;
        }

        if (resultado instanceof Boolean booleanResult) {
            return booleanResult;
        }

        if (resultado instanceof Number numberResult) {
            return numberResult.intValue() > 0;
        }

        return true;
    }

    private void limpiarSesionLocal() {
        try {
            Method cerrarSesion = Session.class.getMethod("cerrarSesion");
            cerrarSesion.invoke(null);
            return;
        } catch (Exception ignored) {
        }

        try {
            Method logout = Session.class.getMethod("logout");
            logout.invoke(null);
            return;
        } catch (Exception ignored) {
        }

        try {
            Method clear = Session.class.getMethod("clear");
            clear.invoke(null);
            return;
        } catch (Exception ignored) {
        }

        try {
            Method setUser = Session.class.getMethod("setUser", User.class);
            setUser.invoke(null, new Object[]{null});
        } catch (Exception ignored) {
        }
    }

    private void volverALogin() {
        try {
            if (settingsScroll == null || settingsScroll.getScene() == null) {
                return;
            }

            URL loginUrl = getClass().getResource("/com/example/takeanote/views/auth/login.fxml");

            if (loginUrl == null) {
                return;
            }

            FXMLLoader loader = new FXMLLoader(loginUrl, obtenerBundle());
            Parent loginView = loader.load();

            Stage stage = (Stage) settingsScroll.getScene().getWindow();

            double width = stage.getScene() != null ? stage.getScene().getWidth() : 1100;
            double height = stage.getScene() != null ? stage.getScene().getHeight() : 700;

            stage.setScene(new Scene(loginView, width, height));
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mostrarInfo(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType(t("common.accept", "Aceptar"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);
        alert.showAndWait();
    }

    private void mostrarError(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.setGraphic(null);

        ButtonType aceptarBtn = new ButtonType(t("common.accept", "Aceptar"), ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(aceptarBtn);

        aplicarEstiloDialog(alert);
        alert.showAndWait();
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
        if (settingsScroll == null
                || settingsScroll.getScene() == null
                || settingsScroll.getScene().getRoot() == null) {
            return;
        }

        for (String styleClass : settingsScroll.getScene().getRoot().getStyleClass()) {
            if (styleClass.startsWith("theme-") && !pane.getStyleClass().contains(styleClass)) {
                pane.getStyleClass().add(styleClass);
            }
        }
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
            } else {
                button.getStyleClass().add("settings-dialog-primary-button");
            }
        }
    }

    private void aplicarBotonPeligro(DialogPane pane, ButtonType buttonType) {
        Button button = (Button) pane.lookupButton(buttonType);

        if (button == null) {
            return;
        }

        button.getStyleClass().removeAll(
                "settings-dialog-primary-button",
                "settings-dialog-secondary-button",
                "settings-dialog-danger-button"
        );

        button.getStyleClass().add("settings-dialog-danger-button");
    }

    private ResourceBundle obtenerBundle() {
        if (bundle == null) {
            cargarBundle();
        }

        return bundle;
    }

    private String t(String key, String fallback) {
        try {
            if (bundle == null) {
                cargarBundle();
            }

            if (bundle != null && bundle.containsKey(key)) {
                return bundle.getString(key);
            }

        } catch (Exception ignored) {
        }

        return fallback;
    }
}