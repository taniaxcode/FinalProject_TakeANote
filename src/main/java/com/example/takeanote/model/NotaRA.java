package com.example.takeanote.model;

import javafx.beans.property.*;

public class NotaRA {

    private final IntegerProperty id;
    private final StringProperty ra;
    private final DoubleProperty porcentaje;
    private final DoubleProperty nota;
    private final DoubleProperty total;

    public NotaRA(int id, String ra, double porcentaje, double nota, double total) {
        this.id = new SimpleIntegerProperty(id);
        this.ra = new SimpleStringProperty(ra);
        this.porcentaje = new SimpleDoubleProperty(porcentaje);
        this.nota = new SimpleDoubleProperty(nota);
        this.total = new SimpleDoubleProperty(total);
    }

    public NotaRA(String ra, double porcentaje, double nota, double total) {
        this(0, ra, porcentaje, nota, total);
    }

    public int getId() {
        return id.get();
    }

    public void setId(int id) {
        this.id.set(id);
    }

    public IntegerProperty idProperty() {
        return id;
    }

    public String getRa() {
        return ra.get();
    }

    public void setRa(String ra) {
        this.ra.set(ra);
    }

    public StringProperty raProperty() {
        return ra;
    }

    public double getPorcentaje() {
        return porcentaje.get();
    }

    public void setPorcentaje(double porcentaje) {
        this.porcentaje.set(porcentaje);
        recalcularTotal();
    }

    public DoubleProperty porcentajeProperty() {
        return porcentaje;
    }

    public double getNota() {
        return nota.get();
    }

    public void setNota(double nota) {
        this.nota.set(nota);
        recalcularTotal();
    }

    public DoubleProperty notaProperty() {
        return nota;
    }

    public double getTotal() {
        return total.get();
    }

    public void setTotal(double total) {
        this.total.set(total);
    }

    public DoubleProperty totalProperty() {
        return total;
    }

    private void recalcularTotal() {
        double nuevoTotal = (getPorcentaje() * getNota()) / 100.0;
        this.total.set(nuevoTotal);
    }
}