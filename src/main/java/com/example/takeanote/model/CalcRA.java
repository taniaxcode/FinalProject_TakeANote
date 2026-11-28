package com.example.takeanote.model;

import javafx.beans.property.*;

public class CalcRA {
    private final IntegerProperty id = new SimpleIntegerProperty(0);
    private final IntegerProperty idAsignatura = new SimpleIntegerProperty(0);
    private final StringProperty raNombre = new SimpleStringProperty("");
    private final DoubleProperty raPorcentaje = new SimpleDoubleProperty(0.0);
    private final DoubleProperty raNota = new SimpleDoubleProperty(0.0);
    // Esta es una propiedad calculada (read-only) para la tabla
    private final ReadOnlyDoubleWrapper raNotaFinalCalculada = new ReadOnlyDoubleWrapper(0.0);

    public CalcRA(int idAsignatura, String raNombre, double raPorcentaje, double raNota) {
        this.idAsignatura.set(idAsignatura);
        this.raNombre.set(raNombre);
        this.raPorcentaje.set(raPorcentaje);
        this.raNota.set(raNota);
        actualizarNotaFinal(); // Calculamos la nota final inicial

        // Listener para recalcular automáticamente cuando cambien porcentaje o nota
        this.raPorcentaje.addListener((obs, oldVal, newVal) -> actualizarNotaFinal());
        this.raNota.addListener((obs, oldVal, newVal) -> actualizarNotaFinal());
    }

    private void actualizarNotaFinal() {
        // Fórmula básica: (Porcentaje / 100) * Nota
        double calculado = (this.raPorcentaje.get() / 100.0) * this.raNota.get();
        // Redondeamos a dos decimales
        calculado = Math.round(calculado * 100.0) / 100.0;
        this.raNotaFinalCalculada.set(calculado);
    }

    // --- GETTERS Y SETTERS CON PROPERTIES PARA JAVAFX ---
    // (Te los pongo completos porque son necesarios para el bindings de la tabla)

    public IntegerProperty idProperty() { return id; }
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }

    public IntegerProperty idAsignaturaProperty() { return idAsignatura; }
    public int getIdAsignatura() { return idAsignatura.get(); }

    public StringProperty raNombreProperty() { return raNombre; }
    public String getRaNombre() { return raNombre.get(); }
    public void setRaNombre(String raNombre) { this.raNombre.set(raNombre); }

    public DoubleProperty raPorcentajeProperty() { return raPorcentaje; }
    public double getRaPorcentaje() { return raPorcentaje.get(); }
    public void setRaPorcentaje(double raPorcentaje) { this.raPorcentaje.set(raPorcentaje); }

    public DoubleProperty raNotaProperty() { return raNota; }
    public double getRaNota() { return raNota.get(); }
    public void setRaNota(double raNota) { this.raNota.set(raNota); }

    public ReadOnlyDoubleProperty raNotaFinalCalculadaProperty() { return raNotaFinalCalculada.getReadOnlyProperty(); }
    public double getRaNotaFinalCalculada() { return raNotaFinalCalculada.get(); }
}