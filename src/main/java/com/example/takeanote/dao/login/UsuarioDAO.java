package com.example.takeanote.dao.login;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.User;
import com.example.takeanote.security.PasswordUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UsuarioDAO {

    public boolean existeCorreo(String correo) {
        String sql = """
                SELECT 1
                FROM usuario
                WHERE LOWER(correo) = LOWER(?)
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error comprobando correo: " + e.getMessage(), e);
        }
    }
    public boolean eliminarUsuario(long idUsuario) {
        if (idUsuario <= 0) {
            return false;
        }

        String sql = """
            DELETE FROM usuario
            WHERE id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error eliminando usuario: " + e.getMessage(), e);
        }
    }


    public boolean registrarUsuario(String nombre, String correo, String hashContrasena) {
        String sql = """
                INSERT INTO usuario (nombre, correo, contrasena_hash)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, limpiarTexto(nombre));
            ps.setString(2, normalizarCorreo(correo));
            ps.setString(3, hashContrasena);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error registrando usuario: " + e.getMessage(), e);
        }
    }

    public String obtenerHashPorCorreo(String correo) {
        String sql = """
                SELECT contrasena_hash
                FROM usuario
                WHERE LOWER(correo) = LOWER(?)
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("contrasena_hash");
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo contraseña del usuario: " + e.getMessage(), e);
        }

        return null;
    }

    public boolean marcarCorreoVerificado(int idUsuario) {
        String sql = """
                UPDATE usuario
                SET correo_verificado = TRUE
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error marcando correo como verificado: " + e.getMessage(), e);
        }
    }

    public boolean actualizarPassword(long idUsuario, String nuevaPasswordHash) {
        String sql = """
                UPDATE usuario
                SET contrasena_hash = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevaPasswordHash);
            ps.setLong(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error actualizando contraseña: " + e.getMessage(), e);
        }
    }

    public User getUserByEmail(String email) {
        String sql = """
            SELECT id, nombre, correo
            FROM usuario
            WHERE LOWER(correo) = LOWER(?)
            LIMIT 1
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(email));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("correo")
                    );
                }
            }

        } catch (SQLException e) {
            System.err.println("Error obteniendo usuario por correo: " + e.getMessage());
        }

        return null;
    }
    public String obtenerHashPorId(long idUsuario) {
        String sql = """
                SELECT contrasena_hash
                FROM usuario
                WHERE id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("contrasena_hash");
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo hash por ID: " + e.getMessage(), e);
        }

        return null;
    }

    public Optional<Integer> obtenerIdPorCorreo(String correo) {
        String sql = """
                SELECT id
                FROM usuario
                WHERE LOWER(correo) = LOWER(?)
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getInt("id"));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo ID por correo: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    public Optional<User> obtenerUsuarioPorCorreo(String correo) {
        String sql = """
            SELECT id, nombre, correo
            FROM usuario
            WHERE LOWER(correo) = LOWER(?)
            LIMIT 1
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new User(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("correo")
                    ));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo usuario por correo: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    public boolean esPasswordActual(String correo, String nuevaPassword) {
        String sql = "SELECT contrasena_hash FROM usuario WHERE correo = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, correo);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String passwordGuardada = rs.getString("contrasena_hash");

                    return PasswordUtils.verifyPassword(nuevaPassword, passwordGuardada);                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
    public boolean existeUsuario(long idUsuario) {
        String sql = """
                SELECT 1
                FROM usuario
                WHERE id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error comprobando usuario: " + e.getMessage(), e);
        }
    }

    private String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }

    private String limpiarTexto(String texto) {
        return texto == null ? "" : texto.trim();
    }
}