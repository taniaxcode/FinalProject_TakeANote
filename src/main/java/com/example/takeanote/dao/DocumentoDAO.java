package com.example.takeanote.dao;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.SharedFile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class DocumentoDAO {

    /*
     * =========================================================
     * GUARDAR ARCHIVO EN BASE DE DATOS
     * =========================================================
     */

    public int guardarArchivo(String nombre, String tipo, byte[] contenido, String salaId, int usuarioId) {
        if (nombre == null || nombre.isBlank()
                || contenido == null || contenido.length == 0
                || salaId == null || salaId.isBlank()
                || usuarioId <= 0) {
            return -1;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO archivo_compartido (nombre, tipo, contenido, sala_id, usuario_id)
            VALUES (?, ?, ?, ?, ?)
            """ : """
                INSERT INTO archivo_compartido (nombre, tipo, contenido, sala_id, usuario_id)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = DatabaseConnection.isDemoMode()
                 ? conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                 : conn.prepareStatement(sql)) {

            ps.setString(1, nombre.trim());
            ps.setString(2, normalizarTipo(tipo));
            ps.setBytes(3, contenido);
            ps.setString(4, normalizarSala(salaId));
            ps.setInt(5, usuarioId);

            if (DatabaseConnection.isDemoMode()) {
                if (ps.executeUpdate() > 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            return keys.getInt(1);
                        }
                    }
                }
                return -1;
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al guardar archivo: " + e.getMessage());
        }

        return -1;
    }

    /*
     * =========================================================
     * MÉTODO ANTIGUO DE COMPATIBILIDAD
     * =========================================================
     *
     * Lo dejamos para que no rompa si alguna clase vieja todavía lo llama,
     * pero ya no guarda ruta porque la columna ruta no existe en la tabla actual.
     */

    @Deprecated
    public void guardarArchivo(String nombre, String tipo, String ruta, String salaId, int usuarioId) {
        System.err.println("guardarArchivo(nombre, tipo, ruta, salaId, usuarioId) está obsoleto. Usa guardarArchivo con byte[].");
    }

    /*
     * =========================================================
     * OBTENER ARCHIVOS DE UNA SALA
     * =========================================================
     */

    public List<SharedFile> getArchivosPorSala(String salaId) {
        List<SharedFile> lista = new ArrayList<>();

        if (salaId == null || salaId.isBlank()) {
            return lista;
        }

        String sql = """
                SELECT id, nombre, tipo
                FROM archivo_compartido
                WHERE sala_id = ?
                ORDER BY fecha_subida DESC, id DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarSala(salaId));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new SharedFile(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("tipo"),
                            ""
                    ));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener archivos de la sala: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * OBTENER ARCHIVO POR ID
     * =========================================================
     */

    public SharedFile getArchivoPorId(int archivoId) {
        if (archivoId <= 0) {
            return null;
        }

        String sql = """
                SELECT id, nombre, tipo
                FROM archivo_compartido
                WHERE id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, archivoId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SharedFile(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("tipo"),
                            ""
                    );
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener archivo por ID: " + e.getMessage());
        }

        return null;
    }

    /*
     * =========================================================
     * DESCARGAR CONTENIDO
     * =========================================================
     */

    public byte[] obtenerContenidoArchivo(int archivoId) {
        if (archivoId <= 0) {
            return null;
        }

        String sql = """
                SELECT contenido
                FROM archivo_compartido
                WHERE id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, archivoId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBytes("contenido");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener contenido del archivo: " + e.getMessage());
        }

        return null;
    }

    /*
     * =========================================================
     * ELIMINAR ARCHIVO
     * =========================================================
     *
     * Solo puede borrar el archivo el usuario que lo subió.
     */

    public boolean eliminarArchivo(int archivoId, int usuarioId) {
        if (archivoId <= 0 || usuarioId <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM archivo_compartido
                WHERE id = ?
                  AND usuario_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, archivoId);
            ps.setInt(2, usuarioId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar archivo: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * VALIDACIONES ÚTILES
     * =========================================================
     */

    public boolean archivoPerteneceASala(int archivoId, String salaId) {
        if (archivoId <= 0 || salaId == null || salaId.isBlank()) {
            return false;
        }

        String sql = """
                SELECT 1
                FROM archivo_compartido
                WHERE id = ?
                  AND sala_id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, archivoId);
            ps.setString(2, normalizarSala(salaId));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            System.err.println("Error al comprobar sala del archivo: " + e.getMessage());
            return false;
        }
    }

    public int contarArchivosPorSala(String salaId) {
        if (salaId == null || salaId.isBlank()) {
            return 0;
        }

        String sql = """
                SELECT COUNT(*) AS total
                FROM archivo_compartido
                WHERE sala_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarSala(salaId));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al contar archivos de sala: " + e.getMessage());
        }

        return 0;
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private String normalizarSala(String salaId) {
        return salaId == null ? "" : salaId.trim().toUpperCase();
    }

    private String normalizarTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return "archivo";
        }

        return tipo.trim().toLowerCase();
    }
}