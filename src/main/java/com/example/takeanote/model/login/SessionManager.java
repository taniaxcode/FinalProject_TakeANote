package com.example.takeanote.model.login;

public class SessionManager {

    private static Integer usuarioId;
    private static String correo;
    private static String nombre;

    private SessionManager() {
    }

    public static void iniciarSesion(Integer id, String userCorreo, String userNombre) {
        usuarioId = id;
        correo = userCorreo;
        nombre = userNombre;
    }

    public static void cerrarSesion() {
        usuarioId = null;
        correo = null;
        nombre = null;
    }

    public static Integer getUsuarioId() {
        return usuarioId;
    }

    public static String getCorreo() {
        return correo;
    }

    public static String getNombre() {
        return nombre;
    }

    public static boolean haySesionActiva() {
        return usuarioId != null;
    }
}