package com.example.takeanote.dao.chat;

import com.example.takeanote.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class SalaActividadDAO {

    /*
     * Registra o actualiza la actividad del usuario en una sala.
     * Usa UPSERT: si ya existe sala_id + usuario_id, solo actualiza ultima_conexion.
     */
    public boolean registrarActividad(String salaId, int usuarioId) {
        if (salaId == null || salaId.isBlank() || usuarioId <= 0) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            MERGE INTO sala_actividad (sala_id, usuario_id, ultima_conexion)
            KEY (sala_id, usuario_id)
            VALUES (?, ?, CURRENT_TIMESTAMP)
            """ : """
                INSERT INTO sala_actividad (sala_id, usuario_id, ultima_conexion)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (sala_id, usuario_id)
                DO UPDATE SET ultima_conexion = CURRENT_TIMESTAMP
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarSala(salaId));
            ps.setInt(2, usuarioId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al registrar actividad de sala: " + e.getMessage());
            return false;
        }
    }

    /*
     * Cuenta usuarios online de una sala.
     * Consideramos online a quien haya actualizado actividad en los últimos 30 segundos.
     */
    public int contarMiembrosOnline(String salaId) {
        if (salaId == null || salaId.isBlank()) {
            return 0;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            SELECT COUNT(DISTINCT usuario_id) AS total
            FROM sala_actividad
            WHERE sala_id = ?
              AND ultima_conexion >= DATEADD('SECOND', -30, CURRENT_TIMESTAMP)
            """ : """
                SELECT COUNT(DISTINCT usuario_id) AS total
                FROM sala_actividad
                WHERE sala_id = ?
                  AND ultima_conexion >= CURRENT_TIMESTAMP - INTERVAL '30 seconds'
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
            System.err.println("Error al contar miembros online: " + e.getMessage());
        }

        return 0;
    }

    /*
     * Elimina la presencia del usuario al salir de la sala.
     */
    public boolean eliminarActividad(String salaId, int usuarioId) {
        if (salaId == null || salaId.isBlank() || usuarioId <= 0) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            DELETE FROM sala_actividad
            WHERE ultima_conexion < DATEADD('MINUTE', -5, CURRENT_TIMESTAMP)
            """ : """
                DELETE FROM sala_actividad
                WHERE sala_id = ?
                  AND usuario_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarSala(salaId));
            ps.setInt(2, usuarioId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar actividad de sala: " + e.getMessage());
            return false;
        }
    }

    /*
     * Limpieza opcional: borra actividad antigua para que la tabla no crezca sin sentido.
     * Puedes llamarlo al iniciar la app o al entrar/salir de salas.
     */
    public int limpiarActividadAntigua() {
        String sql = """
                DELETE FROM sala_actividad
                WHERE ultima_conexion < CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            return ps.executeUpdate();

        } catch (Exception e) {
            System.err.println("Error al limpiar actividad antigua: " + e.getMessage());
            return 0;
        }
    }

    private String normalizarSala(String salaId) {
        return salaId == null ? "" : salaId.trim().toUpperCase();
    }
}