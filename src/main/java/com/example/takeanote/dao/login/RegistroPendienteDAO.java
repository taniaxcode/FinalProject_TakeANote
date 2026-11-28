package com.example.takeanote.dao.login;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.login.RegistroPendiente;

import java.sql.*;
import java.util.Optional;

public class RegistroPendienteDAO {

    public boolean insertar(RegistroPendiente r) {
        String sql = """
            INSERT INTO REGISTRO_PENDIENTE
            (nombre, correo, contrasena_hash, codigo_hash, fecha_expiracion, intentos)
            VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, r.getNombre());
            ps.setString(2, r.getCorreo());
            ps.setString(3, r.getContrasenaHash());
            ps.setString(4, r.getCodigoHash());
            ps.setTimestamp(5, Timestamp.valueOf(r.getFechaExpiracion()));
            ps.setInt(6, r.getIntentos());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error insertando registro pendiente", e);
        }
    }

    public Optional<RegistroPendiente> obtenerPorCorreo(String correo) {
        String sql = """
            SELECT * FROM REGISTRO_PENDIENTE
            WHERE correo = ?
            LIMIT 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, correo.toLowerCase());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RegistroPendiente r = new RegistroPendiente();

                    r.setId(rs.getInt("id"));
                    r.setNombre(rs.getString("nombre"));
                    r.setCorreo(rs.getString("correo"));
                    r.setContrasenaHash(rs.getString("contrasena_hash"));
                    r.setCodigoHash(rs.getString("codigo_hash"));
                    r.setFechaExpiracion(rs.getTimestamp("fecha_expiracion").toLocalDateTime());
                    r.setIntentos(rs.getInt("intentos"));

                    return Optional.of(r);
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Error obteniendo registro pendiente", e);
        }

        return Optional.empty();
    }

    public boolean eliminarPorCorreo(String correo) {
        String sql = "DELETE FROM REGISTRO_PENDIENTE WHERE correo = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, correo.toLowerCase());
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error eliminando registro pendiente", e);
        }
    }

    public boolean incrementarIntentos(int id) {
        String sql = "UPDATE REGISTRO_PENDIENTE SET intentos = intentos + 1 WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error incrementando intentos", e);
        }
    }
}
