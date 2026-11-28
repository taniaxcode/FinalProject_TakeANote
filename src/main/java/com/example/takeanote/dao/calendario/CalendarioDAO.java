package com.example.takeanote.dao.calendario;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.calendario.Calendario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarioDAO {

    /*
     * =========================================================
     * GUARDAR EVENTO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean guardarCalendario(Calendario calendario, int idUsuario) {
        if (!esCalendarioValido(calendario) || idUsuario <= 0) {
            return false;
        }

        String sql = """
                INSERT INTO eventos (titulo, fecha, hora, descripcion, id_usuario)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, calendario.getTitulo().trim());
            ps.setDate(2, Date.valueOf(calendario.getFecha()));
            ps.setTime(3, Time.valueOf(calendario.getHora()));
            ps.setString(4, limpiarTexto(calendario.getDescripcion()));
            ps.setInt(5, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al guardar evento: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * Ya no recomendado porque eventos.id_usuario es obligatorio.
     */
    @Deprecated
    public boolean guardarCalendario(Calendario calendario) {
        System.err.println("guardarCalendario(calendario) está obsoleto. Usa guardarCalendario(calendario, idUsuario).");
        return false;
    }

    /*
     * =========================================================
     * ACTUALIZAR EVENTO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarCalendario(Calendario calendario, int idUsuario) {
        if (!esCalendarioValido(calendario) || calendario.getId() <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = """
                UPDATE eventos
                SET titulo = ?,
                    fecha = ?,
                    hora = ?,
                    descripcion = ?
                WHERE id = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, calendario.getTitulo().trim());
            ps.setDate(2, Date.valueOf(calendario.getFecha()));
            ps.setTime(3, Time.valueOf(calendario.getHora()));
            ps.setString(4, limpiarTexto(calendario.getDescripcion()));
            ps.setInt(5, calendario.getId());
            ps.setInt(6, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar evento: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque no valida usuario.
     */
    @Deprecated
    public boolean actualizarCalendario(Calendario calendario) {
        if (!esCalendarioValido(calendario) || calendario.getId() <= 0) {
            return false;
        }

        String sql = """
                UPDATE eventos
                SET titulo = ?,
                    fecha = ?,
                    hora = ?,
                    descripcion = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, calendario.getTitulo().trim());
            ps.setDate(2, Date.valueOf(calendario.getFecha()));
            ps.setTime(3, Time.valueOf(calendario.getHora()));
            ps.setString(4, limpiarTexto(calendario.getDescripcion()));
            ps.setInt(5, calendario.getId());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar evento sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ELIMINAR EVENTO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean eliminarCalendario(int idEvento, int idUsuario) {
        if (idEvento <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM eventos
                WHERE id = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEvento);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar evento: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede borrar eventos de otro usuario.
     */
    @Deprecated
    public boolean eliminarCalendario(int idEvento) {
        if (idEvento <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM eventos
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEvento);
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar evento sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * OBTENER EVENTOS ENTRE FECHAS - SEGURO POR USUARIO
     * =========================================================
     */

    public Map<LocalDate, List<Calendario>> obtenerEventosEntreFechas(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            int idUsuario
    ) {
        Map<LocalDate, List<Calendario>> eventosPorFecha = new HashMap<>();

        if (fechaInicio == null || fechaFin == null || idUsuario <= 0) {
            return eventosPorFecha;
        }

        String sql = """
                SELECT id, titulo, fecha, hora, descripcion
                FROM eventos
                WHERE fecha BETWEEN ? AND ?
                  AND id_usuario = ?
                ORDER BY fecha ASC, hora ASC, id ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(fechaInicio));
            ps.setDate(2, Date.valueOf(fechaFin));
            ps.setInt(3, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Calendario calendario = mapCalendario(rs);

                    eventosPorFecha
                            .computeIfAbsent(calendario.getFecha(), k -> new ArrayList<>())
                            .add(calendario);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener eventos entre fechas: " + e.getMessage());
        }

        return eventosPorFecha;
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque devuelve eventos de todos los usuarios.
     */
    @Deprecated
    public Map<LocalDate, List<Calendario>> obtenerEventosEntreFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        Map<LocalDate, List<Calendario>> eventosPorFecha = new HashMap<>();

        if (fechaInicio == null || fechaFin == null) {
            return eventosPorFecha;
        }

        String sql = """
                SELECT id, titulo, fecha, hora, descripcion
                FROM eventos
                WHERE fecha BETWEEN ? AND ?
                ORDER BY fecha ASC, hora ASC, id ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(fechaInicio));
            ps.setDate(2, Date.valueOf(fechaFin));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Calendario calendario = mapCalendario(rs);

                    eventosPorFecha
                            .computeIfAbsent(calendario.getFecha(), k -> new ArrayList<>())
                            .add(calendario);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener eventos sin usuario: " + e.getMessage());
        }

        return eventosPorFecha;
    }

    /*
     * =========================================================
     * OBTENER EVENTO POR ID - SEGURO POR USUARIO
     * =========================================================
     */

    public Calendario obtenerEventoPorId(int idEvento, int idUsuario) {
        if (idEvento <= 0 || idUsuario <= 0) {
            return null;
        }

        String sql = """
                SELECT id, titulo, fecha, hora, descripcion
                FROM eventos
                WHERE id = ?
                  AND id_usuario = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEvento);
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCalendario(rs);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener evento por ID: " + e.getMessage());
        }

        return null;
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private Calendario mapCalendario(ResultSet rs) throws Exception {
        Calendario calendario = new Calendario();

        calendario.setId(rs.getInt("id"));
        calendario.setTitulo(rs.getString("titulo"));
        calendario.setFecha(rs.getDate("fecha").toLocalDate());

        Time horaSql = rs.getTime("hora");
        if (horaSql != null) {
            calendario.setHora(horaSql.toLocalTime());
        }

        calendario.setDescripcion(rs.getString("descripcion"));

        return calendario;
    }

    private boolean esCalendarioValido(Calendario calendario) {
        return calendario != null
                && calendario.getTitulo() != null
                && !calendario.getTitulo().trim().isEmpty()
                && calendario.getFecha() != null
                && calendario.getHora() != null;
    }

    private String limpiarTexto(String texto) {
        return texto == null ? "" : texto.trim();
    }
}