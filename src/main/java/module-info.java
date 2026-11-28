module com.example.takeanote {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires java.sql;
    requires com.h2database;
    requires jbcrypt;
    requires javafx.web;
    requires jakarta.mail;
    requires java.net.http;
    requires org.apache.pdfbox;
    requires java.desktop;
    requires java.prefs;
    requires jcef;
    requires jcefmaven;
    requires javafx.swing;


    opens com.example.takeanote to javafx.fxml;
    exports com.example.takeanote;

    exports com.example.takeanote.controller;
    opens com.example.takeanote.controller to javafx.fxml;

    exports com.example.takeanote.model;
    opens com.example.takeanote.model to javafx.fxml;

    exports com.example.takeanote.model.home;
    opens com.example.takeanote.model.home to javafx.fxml;

    opens com.example.takeanote.controller.home to javafx.fxml;

    exports com.example.takeanote.model.login;
    opens com.example.takeanote.model.login to javafx.fxml;

    opens com.example.takeanote.controller.login to javafx.fxml;

    opens com.example.takeanote.controller.asignatura to javafx.fxml;

    exports com.example.takeanote.controller.chat;
    opens com.example.takeanote.controller.chat to javafx.fxml;

    exports com.example.takeanote.model.chat;
    opens com.example.takeanote.model.chat to javafx.fxml;

    exports com.example.takeanote.controller.calendario;
    opens com.example.takeanote.controller.calendario to javafx.fxml;

    exports com.example.takeanote.theme;
    opens com.example.takeanote.theme to javafx.fxml;
    exports com.example.takeanote.controller.calculadora;
    opens com.example.takeanote.controller.calculadora to javafx.fxml;
    exports com.example.takeanote.model.asignatura;
    opens com.example.takeanote.model.asignatura to javafx.fxml;
}