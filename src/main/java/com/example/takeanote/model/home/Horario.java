package com.example.takeanote.model.home;

import java.time.LocalTime;

public class Horario {

    private int id;
    private String diaSemana;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String nombreBloque;
    private String aula;

    public Horario(int id, String diaSemana, LocalTime horaInicio, LocalTime horaFin, String nombreBloque, String aula) {
        this.id = id;
        this.diaSemana = diaSemana;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.nombreBloque = nombreBloque;
        this.aula = aula;
    }

    public int getId() {
        return id;
    }

    public String getDiaSemana() {
        return diaSemana;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public String getNombreBloque() {
        return nombreBloque;
    }

    public String getAula() {
        return aula;
    }
}
