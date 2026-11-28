package com.example.takeanote.service;

import com.example.takeanote.DemoMode;
import com.example.takeanote.model.User;
import com.example.takeanote.security.PasswordUtils;
import com.example.takeanote.dao.login.UsuarioDAO;

public class AuthService {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public String registrar(String nombre, String email, String password, String confirmPassword) throws Exception {
        if (nombre == null || nombre.isBlank()) {
            throw new Exception("El nombre es obligatorio");
        }

        if (email == null || email.isBlank()) {
            throw new Exception("El correo es obligatorio");
        }

        if (password == null || password.isBlank()) {
            throw new Exception("La contraseña es obligatoria");
        }

        if (confirmPassword == null || confirmPassword.isBlank()) {
            throw new Exception("Debes confirmar la contraseña");
        }

        if (!password.equals(confirmPassword)) {
            throw new Exception("Las contraseñas no coinciden");
        }

        if (password.length() < 6) {
            throw new Exception("La contraseña debe tener al menos 6 caracteres");
        }

        if (usuarioDAO.existeCorreo(email)) {
            throw new Exception("Ya existe una cuenta con ese correo");
        }

        String hashContrasena = PasswordUtils.hashPassword(password);

        boolean registrado = usuarioDAO.registrarUsuario(nombre, email, hashContrasena);

        if (!registrado) {
            throw new Exception("No se pudo registrar el usuario");
        }

        return "OK";
    }

    public User login(String email, String password) throws Exception {
        if (DemoMode.isEnabled()) {
            return DemoMode.authenticate(email, password);
        }

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new Exception("Faltan datos");
        }

        String hashGuardado = usuarioDAO.obtenerHashPorCorreo(email);

        if (hashGuardado == null) {
            throw new Exception("Credenciales inválidas");
        }

        boolean passwordCorrecta = PasswordUtils.verifyPassword(password, hashGuardado);

        if (!passwordCorrecta) {
            throw new Exception("Credenciales inválidas");
        }

        // EN VEZ DE: return new User(1, email.toLowerCase());
        // USA EL DAO PARA TRAER AL USUARIO REAL:
        User user = usuarioDAO.getUserByEmail(email);
        if (user == null) throw new Exception("Error al recuperar datos del usuario");

        return user;
    }


    public User findUserByEmail(String email) {
        // Aquí simplemente llamas a tu DAO (que es el que sabe de SQL)
        return usuarioDAO.getUserByEmail(email);
    }
}