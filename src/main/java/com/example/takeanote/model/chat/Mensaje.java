package com.example.takeanote.model.chat;

import java.sql.Timestamp;

public class Mensaje {
    private int id;
    private String remitente;
    private String contenido;
    private Timestamp fechaEnvio;

    // Constructor para cuando creamos un mensaje nuevo para enviar
    public Mensaje(String remitente, String contenido) {
        this.remitente = remitente;
        this.contenido = contenido;
    }

    // Constructor para cuando leemos mensajes de la base de datos
    public Mensaje(int id, String remitente, String contenido, Timestamp fechaEnvio) {
        this.id = id;
        this.remitente = remitente;
        this.contenido = contenido;
        this.fechaEnvio = fechaEnvio;
    }

    // Getters (necesarios para mostrar los datos en la interfaz)
    public String getRemitente() { return remitente; }
    public String getContenido() { return contenido; }
    public Timestamp getFechaEnvio() { return fechaEnvio; }

    @Override
    public String toString() {
        return remitente + ": " + contenido;
    }
}

