package com.example.takeanote.model.chat;

import javafx.embed.swing.SwingNode;
import javafx.scene.layout.StackPane;
import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;
import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.io.File;

public class JcefVideoCallPane extends StackPane {

    private static CefApp cefApp;

    private final SwingNode swingNode = new SwingNode();

    private CefClient client;
    private CefBrowser browser;
    private String currentUrl;

    public JcefVideoCallPane(String url) {
        this.currentUrl = url;

        getStyleClass().add("jcef-video-pane");
        getChildren().add(swingNode);

        initializeBrowser(url);
    }

    private void initializeBrowser(String url) {
        SwingUtilities.invokeLater(() -> {
            try {
                CefApp app = getOrCreateCefApp();

                client = app.createClient();
                browser = client.createBrowser(url, false, false);

                JPanel panel = new JPanel(new BorderLayout());
                panel.add(browser.getUIComponent(), BorderLayout.CENTER);

                swingNode.setContent(panel);

                browser.createImmediately();

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public void load(String url) {
        this.currentUrl = url;

        SwingUtilities.invokeLater(() -> {
            if (browser != null) {
                browser.loadURL(url);
            }
        });
    }

    public String getCurrentUrl() {
        return currentUrl;
    }

    public void closeBrowser() {
        SwingUtilities.invokeLater(() -> {
            try {
                if (browser != null) {
                    browser.close(true);
                    browser = null;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private static synchronized CefApp getOrCreateCefApp() throws Exception {
        if (cefApp != null) {
            return cefApp;
        }

        CefAppBuilder builder = new CefAppBuilder();

        builder.setInstallDir(new File("jcef-bundle"));
        builder.getCefSettings().windowless_rendering_enabled = false;

        builder.addJcefArgs("--enable-media-stream");

        /*
         * Solo para pruebas:
         * autoacepta permisos de cámara y micrófono.
         * En versión final puedes quitarlo.
         */
        builder.addJcefArgs("--use-fake-ui-for-media-stream");

        builder.setAppHandler(new MavenCefAppHandlerAdapter() {});

        cefApp = builder.build();
        return cefApp;
    }
}