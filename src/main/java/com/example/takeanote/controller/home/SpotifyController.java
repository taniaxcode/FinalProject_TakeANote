package com.example.takeanote.controller.home;

import javafx.fxml.FXML;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

public class SpotifyController {

    @FXML
    private WebView spotifyWebView;

    @FXML
    private void initialize() {
        WebEngine engine = spotifyWebView.getEngine();

        String embedUrl = "https://open.spotify.com/embed/playlist/37i9dQZF1DXcBWIGoYBM5M?utm_source=generator";

        String html = """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <style>
                        html, body {
                            margin: 0;
                            padding: 0;
                            width: 100%%;
                            height: 100%%;
                            background: transparent;
                            overflow: hidden;
                        }

                        .wrap {
                            width: 100%%;
                            height: 100%%;
                            display: flex;
                            align-items: stretch;
                            justify-content: stretch;
                            background: transparent;
                        }

                        iframe {
                            border: 0;
                            width: 100%%;
                            height: 100%%;
                            border-radius: 18px;
                        }
                    </style>
                </head>
                <body>
                    <div class="wrap">
                        <iframe
                            src="%s"
                            allow="autoplay; clipboard-write; encrypted-media; fullscreen; picture-in-picture"
                            loading="lazy">
                        </iframe>
                    </div>
                </body>
                </html>
                """.formatted(embedUrl);

        engine.loadContent(html);
    }
}