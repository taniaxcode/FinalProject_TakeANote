package com.example.takeanote.model.chat;

import java.sql.Timestamp;

public class MensajeHome {

    private final String idSala;
    private final String tituloSala;
    private final String remitente;
    private final String contenido;
    private final Timestamp fechaEnvio;

    public MensajeHome(String idSala, String tituloSala, String remitente, String contenido, Timestamp fechaEnvio) {
        this.idSala = idSala;
        this.tituloSala = tituloSala;
        this.remitente = remitente;
        this.contenido = contenido;
        this.fechaEnvio = fechaEnvio;
    }

    public String getIdSala() {
        return idSala;
    }

    public String getTituloSala() {
        return tituloSala;
    }

    public String getRemitente() {
        return remitente;
    }

    public String getContenido() {
        return contenido;
    }

    public Timestamp getFechaEnvio() {
        return fechaEnvio;
    }
}