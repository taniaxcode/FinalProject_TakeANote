package com.example.takeanote.controller.chat;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

public class VideollamadaController {

    @FXML
    private BorderPane root;

    @FXML
    private WebView meetingWebView;

    @FXML
    private Label meetingTitleLabel;

    public void loadMeeting(String roomName, String displayName) {
        if (meetingWebView == null) {
            return;
        }

        if (meetingTitleLabel != null) {
            meetingTitleLabel.setText("Videollamada · " + roomName);
        }

        WebEngine engine = meetingWebView.getEngine();

        String safeRoomName = escapeJs(roomName);
        String safeDisplayName = escapeJs(displayName);

        String html = """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Videollamada</title>
                    <script src="https://meet.jit.si/external_api.js"></script>
                    <style>
                        html, body {
                            margin: 0;
                            padding: 0;
                            width: 100%;
                            height: 100%;
                            overflow: hidden;
                            background: #0f172a;
                            font-family: Arial, sans-serif;
                        }

                        #meet {
                            width: 100vw;
                            height: 100vh;
                        }
                    </style>
                </head>
                <body>
                    <div id="meet"></div>

                    <script>
                        const domain = "meet.jit.si";

                        const options = {
                            roomName: "__ROOM_NAME__",
                            width: "100%",
                            height: "100%",
                            parentNode: document.querySelector("#meet"),
                            userInfo: {
                                displayName: "__DISPLAY_NAME__"
                            },
                            configOverwrite: {
                                prejoinPageEnabled: false,
                                startWithAudioMuted: true
                            },
                            interfaceConfigOverwrite: {
                                MOBILE_APP_PROMO: false
                            }
                        };

                        const api = new JitsiMeetExternalAPI(domain, options);
                    </script>
                </body>
                </html>
                """;

        html = html.replace("__ROOM_NAME__", safeRoomName);
        html = html.replace("__DISPLAY_NAME__", safeDisplayName);

        engine.loadContent(html);
    }

    private String escapeJs(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\"", "\\\"");
    }

    @FXML
    private void onClose() {
        Stage stage = (Stage) root.getScene().getWindow();
        stage.close();
    }
}