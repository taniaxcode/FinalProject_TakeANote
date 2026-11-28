package com.example.takeanote.model.home;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Tarea {

    private int id;
    private String tipo;
    private String prioridad;
    private LocalDateTime fechaFinal;
    private LocalDate fechaCalendario;
    private String estado;
    private int idAsignatura;
    private String correo;


    public Tarea() {
    }

    public Tarea(int id, String tipo, String prioridad, LocalDateTime  fechaFinal,
                 LocalDate fechaCalendario, String estado, int idAsignatura) {
        this.id = id;
        this.tipo = tipo;
        this.prioridad = prioridad;
        this.fechaFinal = fechaFinal;
        this.fechaCalendario = fechaCalendario;
        this.estado = estado;
        this.idAsignatura = idAsignatura;
    }

    public int getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public LocalDateTime  getFechaFinal() {
        return fechaFinal;
    }

    public LocalDate getFechaCalendario() {
        return fechaCalendario;
    }

    public String getEstado() {
        return estado;
    }

    public int getIdAsignatura() {
        return idAsignatura;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public void setFechaFinal(LocalDateTime  fechaFinal) {
        this.fechaFinal = fechaFinal;
    }

    public void setFechaCalendario(LocalDate fechaCalendario) {
        this.fechaCalendario = fechaCalendario;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setIdAsignatura(int idAsignatura) {
        this.idAsignatura = idAsignatura;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }
}