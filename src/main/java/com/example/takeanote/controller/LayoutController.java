package com.example.takeanote.controller;

import com.example.takeanote.DemoMode;
import com.example.takeanote.model.login.SessionManager;
import com.example.takeanote.service.RecordatorioTareasService;
import com.example.takeanote.theme.LanguageManager;
import com.example.takeanote.theme.ThemeManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import com.example.takeanote.controller.asignatura.SubjectsController;
import com.example.takeanote.controller.home.HomeController;

import java.io.IOException;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

public class LayoutController {

    @FXML
    private BorderPane rootLayout;

    @FXML
    private StackPane content;

    @FXML
    private Label demoNoticeLabel;

    @FXML
    private VBox sidebar;

    @FXML
    private Label sidebarTitle;

    @FXML
    private FontIcon toggleSidebarIcon;

    private boolean sidebarExpanded = false;
    private String currentView = "/com/example/takeanote/views/home.fxml";

    @FXML
    private void initialize() {
        demoNoticeLabel.setVisible(DemoMode.isEnabled());
        demoNoticeLabel.setManaged(DemoMode.isEnabled());

        Integer idUsuario = SessionManager.getUsuarioId();

        if (!DemoMode.isEnabled() && idUsuario != null && idUsuario > 0) {
            RecordatorioTareasService.getInstance().iniciar(idUsuario);
        }
        applyTheme(ThemeManager.getTheme());
        loadView(currentView);
        updateSidebarState();
    }

    public StackPane getContentArea() {
        return content;
    }

    public void applyTheme(String themeClass) {
        if (rootLayout == null) {
            return;
        }

        ThemeManager.applyTheme(rootLayout, themeClass);

        if (content != null) {
            for (var node : content.getChildren()) {
                if (node instanceof Parent parent) {
                    ThemeManager.applyTheme(parent);
                }
            }
        }
    }

    public Object loadView(String path) {
        try {
            currentView = path;

            ResourceBundle bundle = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );

            FXMLLoader loader = new FXMLLoader(getClass().getResource(path), bundle);
            Parent view = loader.load();

            ThemeManager.applyTheme(view);

            content.getChildren().setAll(view);

            Object controller = loader.getController();

            if (controller instanceof SettingsController settingsController) {
                settingsController.setLayoutController(this);
            }

            if (controller instanceof HomeController homeController) {
                homeController.setLayoutController(this);
            }

            return controller;

        } catch (IOException e) {
            throw new RuntimeException("No se pudo cargar: " + path, e);
        }
    }

    public void reloadCurrentView() {
        loadView(currentView);
    }

    @FXML
    private void toggleSidebar() {
        sidebarExpanded = !sidebarExpanded;
        updateSidebarState();
    }

    private void updateSidebarState() {
        if (sidebar == null) {
            return;
        }

        if (!sidebar.getStyleClass().contains("sidebar")) {
            sidebar.getStyleClass().add("sidebar");
        }

        sidebar.getStyleClass().removeAll("sidebar-collapsed", "sidebar-expanded");

        if (sidebarExpanded) {
            sidebar.setPrefWidth(220);
            sidebar.setMinWidth(220);
            sidebar.setMaxWidth(220);
            sidebar.getStyleClass().add("sidebar-expanded");

            if (sidebarTitle != null) {
                sidebarTitle.setVisible(true);
                sidebarTitle.setManaged(true);
            }

            for (var node : sidebar.getChildren()) {
                if (node instanceof Button btn) {
                    btn.setContentDisplay(ContentDisplay.LEFT);
                }
            }

            if (toggleSidebarIcon != null) {
                toggleSidebarIcon.setIconLiteral("mdi2c-chevron-left");
            }

        } else {
            sidebar.setPrefWidth(84);
            sidebar.setMinWidth(84);
            sidebar.setMaxWidth(84);
            sidebar.getStyleClass().add("sidebar-collapsed");

            if (sidebarTitle != null) {
                sidebarTitle.setVisible(false);
                sidebarTitle.setManaged(false);
            }

            for (var node : sidebar.getChildren()) {
                if (node instanceof Button btn) {
                    btn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                }
            }

            if (toggleSidebarIcon != null) {
                toggleSidebarIcon.setIconLiteral("mdi2c-chevron-right");
            }
        }
    }

    @FXML
    private void handleLogout() {
        try {
            Preferences prefs = Preferences.userRoot().node("com.example.takeanote");
            prefs.putBoolean("loggedIn", false);

            ResourceBundle bundle = ResourceBundle.getBundle(
                    "com.example.takeanote.i18n.messages",
                    LanguageManager.getLocale()
            );

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/example/takeanote/views/auth/login.fxml"),
                    bundle
            );

            Parent loginView = loader.load();

            rootLayout.getScene().setRoot(loginView);

        } catch (IOException e) {
            throw new RuntimeException("No se pudo cargar la pantalla de login", e);
        }
    }

    public void goNotesAndOpenSubject(int idAsignatura) {
        Object controller = loadView("/com/example/takeanote/views/asignatura/asignaturas.fxml");

        if (controller instanceof SubjectsController subjectsController) {
            subjectsController.abrirAsignaturaPorId(idAsignatura);
        }
    }

    public void goRoomsFromHome() {
        loadView("/com/example/takeanote/views/chat/salasEstudio.fxml");
    }

    @FXML
    private void goHome() {
        loadView("/com/example/takeanote/views/home.fxml");
    }

    @FXML
    private void goCalendar() {
        loadView("/com/example/takeanote/views/calendar.fxml");
    }

    @FXML
    private void goRooms() {
        loadView("/com/example/takeanote/views/chat/salasEstudio.fxml");
    }

    @FXML
    private void goSettings() {
        loadView("/com/example/takeanote/views/settings.fxml");
    }

    @FXML
    private void goNotes() {
        loadView("/com/example/takeanote/views/asignatura/asignaturas.fxml");
    }

    @FXML
    private void goChat() {
        loadView("/com/example/takeanote/views/chat.fxml");
    }

    @FXML
    private void goCalculadora() {
        loadView("/com/example/takeanote/views/calculadora/calculadoraView.fxml");
    }
}
