package com.example.takeanote.model;

public class User {

    private final long id;
    private final String nombre;
    private final String email;

    public User(long id, String nombre, String email) {
        this.id = id;
        this.nombre = nombre == null ? "" : nombre;
        this.email = email == null ? "" : email;
    }

    public User(long id, String email) {
        this(id, "", email);
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEmail() {
        return email;
    }
}