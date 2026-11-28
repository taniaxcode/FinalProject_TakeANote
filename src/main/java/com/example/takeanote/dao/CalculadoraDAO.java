package com.example.takeanote.dao;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.NotaRA;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CalculadoraDAO {

    /*
     * =========================================================
     * OBTENER NOTAS POR ASIGNATURA - SEGURO POR USUARIO
     * =========================================================
     */

    public ObservableList<NotaRA> obtenerNotasPorAsignatura(int idAsignatura, int idUsuario) {
        ObservableList<NotaRA> notas = FXCollections.observableArrayList();

        if (idAsignatura <= 0 || idUsuario <= 0) {
            return notas;
        }

        String sql = """
                SELECT 
                    cn.id,
                    cn.ra,
                    cn.porcentaje,
                    cn.nota,
                    cn.total
                FROM calculadora_notas cn
                INNER JOIN asignatura a
                    ON a.id = cn.id_asignatura
                WHERE cn.id_asignatura = ?
                  AND a.id_usuario = ?
                ORDER BY cn.id ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);
            stmt.setInt(2, idUsuario);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notas.add(mapNotaRA(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener notas por asignatura: " + e.getMessage());
        }

        return notas;
    }

    /*
     * Método antiguo de compatibilidad.
     * Funciona, pero no valida usuario.
     */
    @Deprecated
    public ObservableList<NotaRA> obtenerNotasPorAsignatura(int idAsignatura) {
        ObservableList<NotaRA> notas = FXCollections.observableArrayList();

        if (idAsignatura <= 0) {
            return notas;
        }

        String sql = """
                SELECT 
                    id,
                    ra,
                    porcentaje,
                    nota,
                    total
                FROM calculadora_notas
                WHERE id_asignatura = ?
                ORDER BY id ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notas.add(mapNotaRA(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener notas por asignatura sin usuario: " + e.getMessage());
        }

        return notas;
    }

    /*
     * =========================================================
     * INSERTAR RA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean insertarNuevoRA(
            int idAsignatura,
            int idUsuario,
            String ra,
            double porcentaje,
            double nota,
            double total
    ) {
        if (idAsignatura <= 0 || idUsuario <= 0 || ra == null || ra.trim().isEmpty()) {
            return false;
        }

        if (!asignaturaPerteneceAUsuario(idAsignatura, idUsuario)) {
            System.err.println("No se puede insertar RA: la asignatura no pertenece al usuario.");
            return false;
        }

        String sql = """
                INSERT INTO calculadora_notas (ra, porcentaje, nota, total, id_asignatura)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, ra.trim());
            stmt.setDouble(2, porcentaje);
            stmt.setDouble(3, nota);
            stmt.setDouble(4, total);
            stmt.setInt(5, idAsignatura);

            return stmt.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al insertar nuevo RA: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * Inserta sin validar usuario.
     */
    @Deprecated
    public boolean insertarNuevoRA(
            int idAsignatura,
            String ra,
            double porcentaje,
            double nota,
            double total
    ) {
        if (idAsignatura <= 0 || ra == null || ra.trim().isEmpty()) {
            return false;
        }

        String sql = """
                INSERT INTO calculadora_notas (ra, porcentaje, nota, total, id_asignatura)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, ra.trim());
            stmt.setDouble(2, porcentaje);
            stmt.setDouble(3, nota);
            stmt.setDouble(4, total);
            stmt.setInt(5, idAsignatura);

            return stmt.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al insertar nuevo RA sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ACTUALIZAR UNA RA CONCRETA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarRA(
            int idNota,
            int idAsignatura,
            int idUsuario,
            String ra,
            double porcentaje,
            double nota,
            double total
    ) {
        if (idNota <= 0
                || idAsignatura <= 0
                || idUsuario <= 0
                || ra == null
                || ra.trim().isEmpty()) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            UPDATE calculadora_notas
            SET ra = ?,
                porcentaje = ?,
                nota = ?,
                total = ?
            WHERE id = ?
              AND id_asignatura = ?
              AND EXISTS (
                  SELECT 1 FROM asignatura a
                  WHERE a.id = calculadora_notas.id_asignatura
                AND a.id_usuario = ?
              )
            """ : """
                UPDATE calculadora_notas cn
                SET ra = ?,
                    porcentaje = ?,
                    nota = ?,
                    total = ?
                FROM asignatura a
                WHERE cn.id_asignatura = a.id
                  AND cn.id = ?
                  AND cn.id_asignatura = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, ra.trim());
            stmt.setDouble(2, porcentaje);
            stmt.setDouble(3, nota);
            stmt.setDouble(4, total);
            stmt.setInt(5, idNota);
            stmt.setInt(6, idAsignatura);
            stmt.setInt(7, idUsuario);

            return stmt.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar RA: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ELIMINAR UNA RA CONCRETA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean eliminarRA(int idNota, int idAsignatura, int idUsuario) {
        if (idNota <= 0 || idAsignatura <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            DELETE FROM calculadora_notas
            WHERE id = ?
              AND id_asignatura = ?
              AND EXISTS (
                  SELECT 1 FROM asignatura a
                  WHERE a.id = calculadora_notas.id_asignatura
                AND a.id_usuario = ?
              )
            """ : """
                DELETE FROM calculadora_notas cn
                USING asignatura a
                WHERE cn.id_asignatura = a.id
                  AND cn.id = ?
                  AND cn.id_asignatura = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idNota);
            stmt.setInt(2, idAsignatura);
            stmt.setInt(3, idUsuario);

            return stmt.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar RA: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * BORRAR TODAS LAS NOTAS DE UNA ASIGNATURA
     * =========================================================
     */

    public boolean borrarNotasPorAsignatura(int idAsignatura, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0) {
            return false;
        }

        if (!asignaturaPerteneceAUsuario(idAsignatura, idUsuario)) {
            System.err.println("No se pueden borrar notas: la asignatura no pertenece al usuario.");
            return false;
        }

        String sql = """
                DELETE FROM calculadora_notas
                WHERE id_asignatura = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);
            return stmt.executeUpdate() >= 0;

        } catch (Exception e) {
            System.err.println("Error al borrar notas de asignatura: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * CALCULAR TOTAL DE LA ASIGNATURA
     * =========================================================
     */

    public double calcularTotalAsignatura(int idAsignatura, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0) {
            return 0.0;
        }

        String sql = """
                SELECT COALESCE(SUM(cn.total), 0) AS total_final
                FROM calculadora_notas cn
                INNER JOIN asignatura a
                    ON a.id = cn.id_asignatura
                WHERE cn.id_asignatura = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);
            stmt.setInt(2, idUsuario);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_final");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al calcular total de asignatura: " + e.getMessage());
        }

        return 0.0;
    }

    /*
     * =========================================================
     * CALCULAR PORCENTAJE CUBIERTO
     * =========================================================
     */

    public double calcularPorcentajeCubierto(int idAsignatura, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0) {
            return 0.0;
        }

        String sql = """
                SELECT COALESCE(SUM(cn.porcentaje), 0) AS porcentaje_total
                FROM calculadora_notas cn
                INNER JOIN asignatura a
                    ON a.id = cn.id_asignatura
                WHERE cn.id_asignatura = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);
            stmt.setInt(2, idUsuario);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("porcentaje_total");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al calcular porcentaje cubierto: " + e.getMessage());
        }

        return 0.0;
    }

    /*
     * =========================================================
     * VALIDACIONES
     * =========================================================
     */

    public boolean asignaturaPerteneceAUsuario(int idAsignatura, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = """
                SELECT 1
                FROM asignatura
                WHERE id = ?
                  AND id_usuario = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idAsignatura);
            stmt.setInt(2, idUsuario);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            System.err.println("Error comprobando propiedad de asignatura: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * AUXILIAR
     * =========================================================
     */

    private NotaRA mapNotaRA(ResultSet rs) throws Exception {
        int id = rs.getInt("id");
        String ra = rs.getString("ra");
        double porcentaje = rs.getDouble("porcentaje");
        double nota = rs.getDouble("nota");
        double total = rs.getDouble("total");

        return new NotaRA(id, ra, porcentaje, nota, total);
    }
}