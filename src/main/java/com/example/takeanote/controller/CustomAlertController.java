package com.example.takeanote.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class CustomAlertController {
    @FXML private Label titleLabel;
    @FXML private Label messageLabel;

    public void setAlertData(String title, String message) {
        titleLabel.setText(title.toUpperCase());
        messageLabel.setText(message);
    }

    @FXML
    private void closeAlert() {
        Stage stage = (Stage) titleLabel.getScene().getWindow();
        stage.close();
    }
}