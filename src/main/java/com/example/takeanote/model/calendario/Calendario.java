package com.example.takeanote.model.calendario;

import java.time.LocalDate;
import java.time.LocalTime;

public class Calendario {

    private int id;
    private String titulo;
    private LocalDate fecha;
    private LocalTime hora;
    private String descripcion;

    public Calendario() {
    }

    public Calendario(int id, String titulo, LocalDate fecha, LocalTime hora, String descripcion) {
        this.id = id;
        this.titulo = titulo;
        this.fecha = fecha;
        this.hora = hora;
        this.descripcion = descripcion;
    }

    public Calendario(String titulo, LocalDate fecha, LocalTime hora, String descripcion) {
        this.titulo = titulo;
        this.fecha = fecha;
        this.hora = hora;
        this.descripcion = descripcion;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }


    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHora() {
        return hora;
    }

    public void setHora(LocalTime hora) {
        this.hora = hora;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}