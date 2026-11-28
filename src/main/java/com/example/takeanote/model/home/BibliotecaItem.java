package com.example.takeanote.model.home;

import java.io.File;

public class BibliotecaItem {

    private final String nombre;
    private final String asignatura;
    private final String tipo;
    private final File archivo;
    private final long ultimaModificacion;

    public BibliotecaItem(String nombre, String asignatura, String tipo, File archivo, long ultimaModificacion) {
        this.nombre = nombre;
        this.asignatura = asignatura;
        this.tipo = tipo;
        this.archivo = archivo;
        this.ultimaModificacion = ultimaModificacion;
    }

    public String getNombre() {
        return nombre;
    }

    public String getAsignatura() {
        return asignatura;
    }

    public String getTipo() {
        return tipo;
    }

    public File getArchivo() {
        return archivo;
    }

    public long getUltimaModificacion() {
        return ultimaModificacion;
    }
}