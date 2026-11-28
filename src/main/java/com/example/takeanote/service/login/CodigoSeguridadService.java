package com.example.takeanote.service.login;

import com.example.takeanote.dao.login.CodigoUsuarioDAO;
import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.model.login.CodigoUsuario;
import com.example.takeanote.security.PasswordUtils;
import com.example.takeanote.service.EmailService;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

public class CodigoSeguridadService {

    private final CodigoUsuarioDAO codigoUsuarioDAO = new CodigoUsuarioDAO();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final EmailService emailService = new EmailService();

    public boolean enviarCodigoVerificacion(int idUsuario, String correo) {
        return enviarCodigo(idUsuario, correo, "VERIFICACION", 15);
    }

    public boolean enviarCodigoRecuperacion(int idUsuario, String correo) {
        return enviarCodigo(idUsuario, correo, "RECUPERACION", 10);
    }

    public boolean enviarCodigoRecuperacionPorCorreo(String correo) {
        try {
            Integer idUsuario = usuarioDAO.obtenerIdPorCorreo(correo).orElse(null);

            if (idUsuario == null) {
                return false;
            }

            return enviarCodigoRecuperacion(idUsuario, correo);

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean esLaPasswordActual(String correo, String nuevaPassword) {
        return usuarioDAO.esPasswordActual(correo, nuevaPassword);
    }

    public boolean restablecerPasswordPorCorreo(String correo, String codigoIngresado, String nuevaPassword) {
        try {
            Integer idUsuario = usuarioDAO.obtenerIdPorCorreo(correo).orElse(null);

            if (idUsuario == null) {
                return false;
            }

            return restablecerPassword(idUsuario, codigoIngresado, nuevaPassword);

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean enviarCodigo(int idUsuario, String correo, String tipo, int minutosExpiracion) {
        try {
            String codigoPlano = generarCodigo6Digitos();
            String codigoHash = BCrypt.hashpw(codigoPlano, BCrypt.gensalt());

            codigoUsuarioDAO.invalidarCodigosActivos(idUsuario, tipo);

            CodigoUsuario codigo = new CodigoUsuario();
            codigo.setIdUsuario(idUsuario);
            codigo.setCodigoHash(codigoHash);
            codigo.setTipo(tipo);
            codigo.setFechaExpiracion(LocalDateTime.now().plusMinutes(minutosExpiracion));
            codigo.setUsado(false);
            codigo.setIntentos(0);

            boolean insertado = codigoUsuarioDAO.insertarCodigo(codigo);
            if (!insertado) {
                return false;
            }

            if ("VERIFICACION".equals(tipo)) {
                emailService.enviarCodigoVerificacion(correo, codigoPlano);
            } else if ("RECUPERACION".equals(tipo)) {
                emailService.enviarCodigoRecuperacion(correo, codigoPlano);
            }

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean verificarCorreo(int idUsuario, String codigoIngresado) {
        try {
            Optional<CodigoUsuario> optionalCodigo =
                    codigoUsuarioDAO.obtenerUltimoCodigoActivo(idUsuario, "VERIFICACION");

            if (optionalCodigo.isEmpty()) {
                return false;
            }

            CodigoUsuario codigo = optionalCodigo.get();

            if (codigo.isUsado()) {
                return false;
            }

            if (codigo.getFechaExpiracion().isBefore(LocalDateTime.now())) {
                return false;
            }

            boolean coincide = BCrypt.checkpw(codigoIngresado, codigo.getCodigoHash());

            if (!coincide) {
                codigoUsuarioDAO.incrementarIntentos(codigo.getId());
                return false;
            }

            boolean marcado = codigoUsuarioDAO.marcarComoUsado(codigo.getId());
            boolean verificado = usuarioDAO.marcarCorreoVerificado(idUsuario);

            return marcado && verificado;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean restablecerPassword(int idUsuario, String codigoIngresado, String nuevaPassword) {
        try {
            Optional<CodigoUsuario> optionalCodigo =
                    codigoUsuarioDAO.obtenerUltimoCodigoActivo(idUsuario, "RECUPERACION");

            if (optionalCodigo.isEmpty()) {
                return false;
            }

            CodigoUsuario codigo = optionalCodigo.get();

            if (codigo.isUsado()) {
                return false;
            }

            if (codigo.getFechaExpiracion().isBefore(LocalDateTime.now())) {
                return false;
            }

            boolean coincide = BCrypt.checkpw(codigoIngresado, codigo.getCodigoHash());

            if (!coincide) {
                codigoUsuarioDAO.incrementarIntentos(codigo.getId());
                return false;
            }

            String nuevaPasswordHash = PasswordUtils.hashPassword(nuevaPassword);

            boolean passwordActualizada = usuarioDAO.actualizarPassword(idUsuario, nuevaPasswordHash);
            if (!passwordActualizada) {
                return false;
            }

            codigoUsuarioDAO.marcarComoUsado(codigo.getId());
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private String generarCodigo6Digitos() {
        Random random = new Random();
        int numero = 100000 + random.nextInt(900000);
        return String.valueOf(numero);
    }
}