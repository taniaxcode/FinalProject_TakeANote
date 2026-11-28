package com.example.takeanote.dao.home;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.home.Tarea;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TareaDAO {

    /*
     * =========================================================
     * OBTENER TAREAS - SEGURO POR USUARIO
     * =========================================================
     */

    public List<Tarea> obtenerTareas(int idUsuario) {
        List<Tarea> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT 
                    t.id,
                    t.tipo,
                    t.prioridad,
                    t.fecha_final,
                    t.fecha_calendario,
                    t.estado,
                    t.id_asignatura
                FROM tarea t
                INNER JOIN asignatura a
                    ON a.id = t.id_asignatura
                WHERE a.id_usuario = ?
                ORDER BY t.fecha_final IS NULL, t.fecha_final ASC, t.id DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapTarea(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener tareas del usuario: " + e.getMessage());
        }

        return lista;
    }



    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque devuelve tareas de todos los usuarios.
     */
    @Deprecated
    public List<Tarea> obtenerTareas() {
        List<Tarea> lista = new ArrayList<>();

        String sql = """
                SELECT 
                    id,
                    tipo,
                    prioridad,
                    fecha_final,
                    fecha_calendario,
                    estado,
                    id_asignatura
                FROM tarea
                ORDER BY fecha_final IS NULL, fecha_final ASC, id DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapTarea(rs));
            }

        } catch (Exception e) {
            System.err.println("Error al obtener tareas sin usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * OBTENER POR ASIGNATURA - SEGURO POR USUARIO
     * =========================================================
     */

    public List<Tarea> obtenerPorAsignatura(int idAsignatura, int idUsuario) {
        List<Tarea> lista = new ArrayList<>();

        if (idAsignatura <= 0 || idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT 
                    t.id,
                    t.tipo,
                    t.prioridad,
                    t.fecha_final,
                    t.fecha_calendario,
                    t.estado,
                    t.id_asignatura
                FROM tarea t
                INNER JOIN asignatura a
                    ON a.id = t.id_asignatura
                WHERE t.id_asignatura = ?
                  AND a.id_usuario = ?
                ORDER BY t.fecha_final IS NULL, t.fecha_final ASC, t.id DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idAsignatura);
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapTarea(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener tareas por asignatura: " + e.getMessage());
        }

        return lista;
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque no valida usuario.
     */
    @Deprecated
    public List<Tarea> obtenerPorAsignatura(int idAsignatura) {
        List<Tarea> lista = new ArrayList<>();

        if (idAsignatura <= 0) {
            return lista;
        }

        String sql = """
                SELECT 
                    id,
                    tipo,
                    prioridad,
                    fecha_final,
                    fecha_calendario,
                    estado,
                    id_asignatura
                FROM tarea
                WHERE id_asignatura = ?
                ORDER BY fecha_final IS NULL, fecha_final ASC, id DESC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idAsignatura);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapTarea(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener tareas por asignatura sin usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * INSERTAR TAREA - SEGURO POR USUARIO
     * =========================================================
     */

    /*
     * =========================================================
     * INSERTAR TAREA - SEGURO POR USUARIO
     * Versión compatible: recibe solo fecha y la guarda a las 23:59.
     * =========================================================
     */

    public boolean insertarTarea(String tipo,
                                 String prioridad,
                                 LocalDate fechaFinal,
                                 LocalDate fechaCalendario,
                                 String estado,
                                 int idAsignatura,
                                 int idUsuario) {

        LocalDateTime fechaFinalConHora = fechaFinal != null
                ? fechaFinal.atTime(23, 59)
                : null;

        return insertarTarea(
                tipo,
                prioridad,
                fechaFinalConHora,
                fechaCalendario,
                estado,
                idAsignatura,
                idUsuario
        );
    }

    /*
     * =========================================================
     * INSERTAR TAREA - SEGURO POR USUARIO
     * Versión completa: recibe fecha y hora real de entrega.
     * =========================================================
     */

    public boolean insertarTarea(String tipo,
                                 String prioridad,
                                 LocalDateTime fechaFinal,
                                 LocalDate fechaCalendario,
                                 String estado,
                                 int idAsignatura,
                                 int idUsuario) {
        if (idUsuario <= 0 || idAsignatura <= 0) {
            return false;
        }

        if (tipo == null || tipo.trim().isEmpty()) {
            return false;
        }

        if (!asignaturaPerteneceAUsuario(idAsignatura, idUsuario)) {
            System.err.println("No se puede insertar tarea: la asignatura no pertenece al usuario.");
            return false;
        }

        String sql = """
            INSERT INTO tarea (
                tipo,
                prioridad,
                fecha_final,
                fecha_calendario,
                estado,
                id_asignatura,
                recordatorio_24h_enviado
            )
            VALUES (?, ?, ?, ?, ?, ?, false)
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tipo.trim());
            ps.setString(2, limpiarTexto(prioridad));

            if (fechaFinal != null) {
                ps.setTimestamp(3, Timestamp.valueOf(fechaFinal));
            } else {
                ps.setNull(3, java.sql.Types.TIMESTAMP);
            }

            if (fechaCalendario != null) {
                ps.setDate(4, Date.valueOf(fechaCalendario));
            } else {
                ps.setNull(4, java.sql.Types.DATE);
            }

            ps.setString(5, limpiarTexto(estado));
            ps.setInt(6, idAsignatura);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al insertar tarea: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    /*
     * =========================================================
     * ELIMINAR TAREA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean eliminarTarea(int idTarea, int idUsuario) {
        if (idTarea <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            DELETE FROM tarea
            WHERE id = ?
              AND EXISTS (
                  SELECT 1 FROM asignatura a
                  WHERE a.id = tarea.id_asignatura
                AND a.id_usuario = ?
              )
            """ : """
                DELETE FROM tarea t
                USING asignatura a
                WHERE t.id_asignatura = a.id
                  AND t.id = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idTarea);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar tarea: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede borrar tareas de otro usuario.
     */
    @Deprecated
    public boolean eliminarTarea(int idTarea) {
        if (idTarea <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM tarea
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idTarea);
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar tarea sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ACTUALIZAR ESTADO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarEstadoTarea(int idTarea, String nuevoEstado, int idUsuario) {
        if (idTarea <= 0 || idUsuario <= 0 || nuevoEstado == null || nuevoEstado.trim().isEmpty()) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            UPDATE tarea
            SET estado = ?
            WHERE id = ?
              AND id_asignatura IN (SELECT id FROM asignatura WHERE id_usuario = ?)
            """ : """
                UPDATE tarea t
                SET estado = ?
                FROM asignatura a
                WHERE t.id_asignatura = a.id
                  AND t.id = ?
                  AND a.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado.trim());
            ps.setInt(2, idTarea);
            ps.setInt(3, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar estado de tarea: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede actualizar tareas de otro usuario.
     */
    @Deprecated
    public boolean actualizarEstadoTarea(int idTarea, String nuevoEstado) {
        if (idTarea <= 0 || nuevoEstado == null || nuevoEstado.trim().isEmpty()) {
            return false;
        }

        String sql = """
                UPDATE tarea
                SET estado = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado.trim());
            ps.setInt(2, idTarea);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar estado sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * OBTENER PRIMERA ASIGNATURA - SEGURO POR USUARIO
     * =========================================================
     */

    public Integer obtenerPrimerIdAsignatura(int idUsuario) {
        if (idUsuario <= 0) {
            return null;
        }

        String sql = """
                SELECT id
                FROM asignatura
                WHERE id_usuario = ?
                ORDER BY id ASC
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener primera asignatura del usuario: " + e.getMessage());
        }

        return null;
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede devolver asignatura de otro usuario.
     */
    @Deprecated
    public Integer obtenerPrimerIdAsignatura() {
        String sql = """
                SELECT id
                FROM asignatura
                ORDER BY id ASC
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("id");
            }

        } catch (Exception e) {
            System.err.println("Error al obtener primera asignatura sin usuario: " + e.getMessage());
        }

        return null;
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
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idAsignatura);
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            System.err.println("Error comprobando propiedad de asignatura: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private Tarea mapTarea(ResultSet rs) throws Exception {
        Timestamp fechaFinalSql = rs.getTimestamp("fecha_final");
        Date fechaCalendarioSql = rs.getDate("fecha_calendario");

        Tarea tarea = new Tarea();

        tarea.setId(rs.getInt("id"));
        tarea.setTipo(rs.getString("tipo"));
        tarea.setPrioridad(rs.getString("prioridad"));
        tarea.setFechaFinal(fechaFinalSql != null ? fechaFinalSql.toLocalDateTime() : null);
        tarea.setFechaCalendario(fechaCalendarioSql != null ? fechaCalendarioSql.toLocalDate() : null);
        tarea.setEstado(rs.getString("estado"));
        tarea.setIdAsignatura(rs.getInt("id_asignatura"));

        return tarea;
    }

    private String limpiarTexto(String texto) {
        return texto == null ? "" : texto.trim();
    }


    /*
     * =========================================================
     * ACTUALIZAR TAREA COMPLETA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarTarea(Tarea tarea, int idUsuario) {
        if (tarea == null
                || tarea.getId() <= 0
                || tarea.getIdAsignatura() <= 0
                || idUsuario <= 0
                || tarea.getTipo() == null
                || tarea.getTipo().trim().isEmpty()) {
            return false;
        }

        if (!asignaturaPerteneceAUsuario(tarea.getIdAsignatura(), idUsuario)) {
            System.err.println("No se puede actualizar tarea: la asignatura no pertenece al usuario.");
            return false;
        }

                String sql = DatabaseConnection.isDemoMode() ? """
                                UPDATE tarea
                                SET tipo = ?,
                                        prioridad = ?,
                                        fecha_final = ?,
                                        fecha_calendario = ?,
                                        estado = ?,
                                        id_asignatura = ?
                                WHERE id = ?
                                    AND id_asignatura IN (SELECT id FROM asignatura WHERE id_usuario = ?)
                                """ : """
            UPDATE tarea t
            SET tipo = ?,
                prioridad = ?,
                fecha_final = ?,
                fecha_calendario = ?,
                estado = ?,
                id_asignatura = ?
            FROM asignatura a
            WHERE t.id_asignatura = a.id
              AND t.id = ?
              AND a.id_usuario = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tarea.getTipo().trim());
            ps.setString(2, limpiarTexto(tarea.getPrioridad()));

            if (tarea.getFechaFinal() != null) {
                ps.setTimestamp(3, Timestamp.valueOf(tarea.getFechaFinal()));
            } else {
                ps.setNull(3, java.sql.Types.TIMESTAMP);
            }

            if (tarea.getFechaCalendario() != null) {
                ps.setDate(4, Date.valueOf(tarea.getFechaCalendario()));
            } else {
                ps.setNull(4, java.sql.Types.DATE);
            }

            ps.setString(5, limpiarTexto(tarea.getEstado()));
            ps.setInt(6, tarea.getIdAsignatura());
            ps.setInt(7, tarea.getId());
            ps.setInt(8, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar tarea completa: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * RECORDATORIOS 24H - OBTENER TAREAS PENDIENTES DE AVISO
     * =========================================================
     */

    public List<Tarea> obtenerTareasConRecordatorio24hPendiente(int idUsuario) {
        List<Tarea> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            SELECT
                t.id,
                t.tipo,
                t.prioridad,
                t.fecha_final,
                t.fecha_calendario,
                t.estado,
                t.id_asignatura,
                u.correo AS correo
            FROM tarea t
            INNER JOIN asignatura a ON a.id = t.id_asignatura
            INNER JOIN usuario u ON u.id = a.id_usuario
            WHERE a.id_usuario = ?
              AND t.fecha_final IS NOT NULL
              AND t.fecha_final >= NOW()
              AND t.fecha_final <= DATEADD('HOUR', 24, NOW())
              AND t.recordatorio_24h_enviado = false
              AND LOWER(COALESCE(t.estado, '')) NOT IN (
                    'completada', 'completado', 'finalizada', 'finalizado', 'hecha', 'hecho'
              )
            ORDER BY t.fecha_final ASC
            """ : """
            SELECT 
                t.id,
                t.tipo,
                t.prioridad,
                t.fecha_final,
                t.fecha_calendario,
                t.estado,
                t.id_asignatura,
                u.correo AS correo
            FROM tarea t
            INNER JOIN asignatura a
                ON a.id = t.id_asignatura
            INNER JOIN usuario u
                ON u.id = a.id_usuario
            WHERE a.id_usuario = ?
              AND t.fecha_final IS NOT NULL
              AND t.fecha_final >= NOW()
              AND t.fecha_final <= NOW() + INTERVAL '24 hours'
              AND t.recordatorio_24h_enviado = false
              AND LOWER(COALESCE(t.estado, '')) NOT IN (
                    'completada',
                    'completado',
                    'finalizada',
                    'finalizado',
                    'hecha',
                    'hecho'
              )
            ORDER BY t.fecha_final ASC
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Tarea tarea = mapTarea(rs);
                    tarea.setCorreo(rs.getString("correo"));
                    lista.add(tarea);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener tareas con recordatorio 24h pendiente: " + e.getMessage());
            e.printStackTrace();
        }

        return lista;
    }
    /*
     * =========================================================
     * RECORDATORIOS 24H - MARCAR COMO ENVIADO
     * =========================================================
     */

    public boolean marcarRecordatorio24hEnviado(int idTarea, int idUsuario) {
        if (idTarea <= 0 || idUsuario <= 0) {
            return false;
        }

                String sql = DatabaseConnection.isDemoMode() ? """
                        UPDATE tarea
                        SET recordatorio_24h_enviado = true
                        WHERE id = ?
                            AND id_asignatura IN (SELECT id FROM asignatura WHERE id_usuario = ?)
                        """ : """
            UPDATE tarea t
            SET recordatorio_24h_enviado = true
            FROM asignatura a
            WHERE t.id_asignatura = a.id
              AND t.id = ?
              AND a.id_usuario = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idTarea);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al marcar recordatorio 24h como enviado: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }


}