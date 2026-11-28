package com.example.takeanote.model.chat;

import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;
import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;

public class JcefVideoCallWindow {

    private static CefApp cefApp;

    public static void open(String url) {
        SwingUtilities.invokeLater(() -> {
            try {
                CefApp app = getOrCreateCefApp();

                CefClient client = app.createClient();
                CefBrowser browser = client.createBrowser(url, false, false);

                JFrame frame = new JFrame("TakeANote - Videollamada");
                frame.setLayout(new BorderLayout());
                frame.add(browser.getUIComponent(), BorderLayout.CENTER);
                frame.setSize(1280, 820);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);

                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent e) {
                        browser.close(true);
                    }
                });

                browser.createImmediately();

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

        // Permite cámara y micrófono para WebRTC.
        builder.addJcefArgs("--enable-media-stream");

        // Solo para pruebas: acepta cámara y micro automáticamente.
        // En una versión final puedes quitarlo.
        builder.addJcefArgs("--use-fake-ui-for-media-stream");

        builder.setAppHandler(new MavenCefAppHandlerAdapter() {});

        cefApp = builder.build();
        return cefApp;
    }
}