package com.example.takeanote.service.login;

import com.example.takeanote.dao.login.RegistroPendienteDAO;
import com.example.takeanote.dao.login.UsuarioDAO;
import com.example.takeanote.model.login.RegistroPendiente;
import com.example.takeanote.service.EmailService;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

public class RegistroPendienteService {

    private final RegistroPendienteDAO dao = new RegistroPendienteDAO();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final EmailService emailService = new EmailService();

    public boolean solicitarRegistro(String nombre, String correo, String passwordHash) {
        try {
            String correoNormalizado = normalizarCorreo(correo);

            if (usuarioDAO.existeCorreo(correoNormalizado)) {
                return false;
            }

            dao.eliminarPorCorreo(correoNormalizado);

            String codigoPlano = generarCodigo();
            String codigoHash = BCrypt.hashpw(codigoPlano, BCrypt.gensalt());

            RegistroPendiente r = new RegistroPendiente();
            r.setNombre(nombre.trim());
            r.setCorreo(correoNormalizado);
            r.setContrasenaHash(passwordHash);
            r.setCodigoHash(codigoHash);
            r.setFechaExpiracion(LocalDateTime.now().plusMinutes(15));
            r.setIntentos(0);

            boolean insertado = dao.insertar(r);
            if (!insertado) {
                return false;
            }

            emailService.enviarCodigoVerificacion(correoNormalizado, codigoPlano);
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean confirmarRegistro(String correo, String codigo) {
        try {
            String correoNormalizado = normalizarCorreo(correo);

            Optional<RegistroPendiente> opt = dao.obtenerPorCorreo(correoNormalizado);

            if (opt.isEmpty()) {
                return false;
            }

            RegistroPendiente r = opt.get();

            if (r.getFechaExpiracion() == null || r.getFechaExpiracion().isBefore(LocalDateTime.now())) {
                return false;
            }

            boolean coincide = BCrypt.checkpw(codigo, r.getCodigoHash());

            if (!coincide) {
                dao.incrementarIntentos(r.getId());
                return false;
            }

            boolean creado = usuarioDAO.registrarUsuario(
                    r.getNombre(),
                    r.getCorreo(),
                    r.getContrasenaHash()
            );

            if (!creado) {
                return false;
            }

            Integer id = usuarioDAO.obtenerIdPorCorreo(r.getCorreo()).orElse(null);
            if (id == null) {
                return false;
            }

            boolean verificado = usuarioDAO.marcarCorreoVerificado(id);
            if (!verificado) {
                return false;
            }

            dao.eliminarPorCorreo(r.getCorreo());

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean reenviarCodigo(String correo) {
        try {
            String correoNormalizado = normalizarCorreo(correo);

            Optional<RegistroPendiente> opt = dao.obtenerPorCorreo(correoNormalizado);

            if (opt.isEmpty()) {
                return false;
            }

            RegistroPendiente anterior = opt.get();

            dao.eliminarPorCorreo(correoNormalizado);

            String nuevoCodigoPlano = generarCodigo();
            String nuevoCodigoHash = BCrypt.hashpw(nuevoCodigoPlano, BCrypt.gensalt());

            RegistroPendiente nuevo = new RegistroPendiente();
            nuevo.setNombre(anterior.getNombre());
            nuevo.setCorreo(anterior.getCorreo());
            nuevo.setContrasenaHash(anterior.getContrasenaHash());
            nuevo.setCodigoHash(nuevoCodigoHash);
            nuevo.setFechaExpiracion(LocalDateTime.now().plusMinutes(15));
            nuevo.setIntentos(0);

            boolean insertado = dao.insertar(nuevo);
            if (!insertado) {
                return false;
            }

            emailService.enviarCodigoVerificacion(correoNormalizado, nuevoCodigoPlano);
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private String generarCodigo() {
        return String.valueOf(100000 + new Random().nextInt(900000));
    }

    private String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }
}