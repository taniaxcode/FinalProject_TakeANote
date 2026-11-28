package com.example.takeanote.dao.login;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.login.CodigoUsuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.Optional;

public class CodigoUsuarioDAO {

    public boolean insertarCodigo(CodigoUsuario codigo) {
        String sql = """
                INSERT INTO CODIGO_USUARIO (
                    id_usuario,
                    codigo_hash,
                    tipo,
                    fecha_expiracion,
                    usado,
                    intentos
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, codigo.getIdUsuario());
            ps.setString(2, codigo.getCodigoHash());
            ps.setString(3, codigo.getTipo());
            ps.setTimestamp(4, Timestamp.valueOf(codigo.getFechaExpiracion()));
            ps.setBoolean(5, codigo.isUsado());
            ps.setInt(6, codigo.getIntentos());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error insertando código: " + e.getMessage(), e);
        }
    }

    public boolean invalidarCodigosActivos(int idUsuario, String tipo) {
        String sql = """
                UPDATE CODIGO_USUARIO
                SET usado = true
                WHERE id_usuario = ?
                  AND tipo = ?
                  AND usado = false
                  AND fecha_expiracion > NOW()
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setString(2, tipo);

            ps.executeUpdate();
            return true;

        } catch (Exception e) {
            throw new RuntimeException("Error invalidando códigos activos: " + e.getMessage(), e);
        }
    }

    public Optional<CodigoUsuario> obtenerUltimoCodigoActivo(int idUsuario, String tipo) {
        String sql = """
                SELECT id, id_usuario, codigo_hash, tipo, fecha_expiracion, usado, intentos, creado_en
                FROM CODIGO_USUARIO
                WHERE id_usuario = ?
                  AND tipo = ?
                  AND usado = false
                  AND fecha_expiracion > NOW()
                ORDER BY creado_en DESC
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setString(2, tipo);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearCodigo(rs));
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Error obteniendo último código activo: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    public boolean marcarComoUsado(int idCodigo) {
        String sql = """
                UPDATE CODIGO_USUARIO
                SET usado = true
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idCodigo);
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error marcando código como usado: " + e.getMessage(), e);
        }
    }

    public boolean incrementarIntentos(int idCodigo) {
        String sql = """
                UPDATE CODIGO_USUARIO
                SET intentos = intentos + 1
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idCodigo);
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            throw new RuntimeException("Error incrementando intentos: " + e.getMessage(), e);
        }
    }

    public Optional<CodigoUsuario> obtenerCodigoPorId(int idCodigo) {
        String sql = """
                SELECT id, id_usuario, codigo_hash, tipo, fecha_expiracion, usado, intentos, creado_en
                FROM CODIGO_USUARIO
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idCodigo);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearCodigo(rs));
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Error obteniendo código por ID: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    private CodigoUsuario mapearCodigo(ResultSet rs) throws Exception {
        CodigoUsuario codigo = new CodigoUsuario();

        codigo.setId(rs.getInt("id"));
        codigo.setIdUsuario(rs.getInt("id_usuario"));
        codigo.setCodigoHash(rs.getString("codigo_hash"));
        codigo.setTipo(rs.getString("tipo"));

        Timestamp tsExp = rs.getTimestamp("fecha_expiracion");
        if (tsExp != null) {
            codigo.setFechaExpiracion(tsExp.toLocalDateTime());
        }

        codigo.setUsado(rs.getBoolean("usado"));
        codigo.setIntentos(rs.getInt("intentos"));

        Timestamp tsCreado = rs.getTimestamp("creado_en");
        if (tsCreado != null) {
            codigo.setCreadoEn(tsCreado.toLocalDateTime());
        }

        return codigo;
    }
}