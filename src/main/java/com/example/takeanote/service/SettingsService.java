package com.example.takeanote.service;

import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.security.PasswordUtils;

public class SettingsService {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public boolean cambiarPassword(long idUsuario, String passwordActual, String nuevaPassword) {
        String hashGuardado = usuarioDAO.obtenerHashPorId(idUsuario);

        if (hashGuardado == null || hashGuardado.isBlank()) {
            return false;
        }

        boolean passwordCorrecta = PasswordUtils.verifyPassword(passwordActual, hashGuardado);

        if (!passwordCorrecta) {
            return false;
        }

        String nuevoHash = PasswordUtils.hashPassword(nuevaPassword);

        return usuarioDAO.actualizarPassword(idUsuario, nuevoHash);
    }

    public boolean eliminarUsuario(long idUsuario) {
        return usuarioDAO.eliminarUsuario(idUsuario);
    }
}