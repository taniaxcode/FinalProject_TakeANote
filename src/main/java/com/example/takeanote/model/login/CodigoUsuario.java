package com.example.takeanote.model.login;

import java.time.LocalDateTime;

public class CodigoUsuario {

    private int id;
    private int idUsuario;
    private String codigoHash;
    private String tipo;
    private LocalDateTime fechaExpiracion;
    private boolean usado;
    private int intentos;
    private LocalDateTime creadoEn;

    public CodigoUsuario() {
    }

    public CodigoUsuario(int id, int idUsuario, String codigoHash, String tipo,
                         LocalDateTime fechaExpiracion, boolean usado,
                         int intentos, LocalDateTime creadoEn) {
        this.id = id;
        this.idUsuario = idUsuario;
        this.codigoHash = codigoHash;
        this.tipo = tipo;
        this.fechaExpiracion = fechaExpiracion;
        this.usado = usado;
        this.intentos = intentos;
        this.creadoEn = creadoEn;
    }

    public int getId() {
        return id;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public String getCodigoHash() {
        return codigoHash;
    }

    public String getTipo() {
        return tipo;
    }

    public LocalDateTime getFechaExpiracion() {
        return fechaExpiracion;
    }

    public boolean isUsado() {
        return usado;
    }

    public int getIntentos() {
        return intentos;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public void setCodigoHash(String codigoHash) {
        this.codigoHash = codigoHash;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
        this.fechaExpiracion = fechaExpiracion;
    }

    public void setUsado(boolean usado) {
        this.usado = usado;
    }

    public void setIntentos(int intentos) {
        this.intentos = intentos;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}