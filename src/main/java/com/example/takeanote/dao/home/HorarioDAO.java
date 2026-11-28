package com.example.takeanote.dao.home;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.home.Horario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class HorarioDAO {

    /*
     * =========================================================
     * OBTENER HORARIO - SEGURO POR USUARIO
     * =========================================================
     */

    public List<Horario> obtenerHorario(int idUsuario) {
        List<Horario> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT id, dia_semana, hora_inicio, hora_fin, nombre_bloque, aula
                FROM horario
                WHERE id_usuario = ?
                ORDER BY
                    hora_inicio,
                    CASE dia_semana
                        WHEN 'Lunes' THEN 1
                        WHEN 'Martes' THEN 2
                        WHEN 'Miercoles' THEN 3
                        WHEN 'Jueves' THEN 4
                        WHEN 'Viernes' THEN 5
                        WHEN 'Sabado' THEN 6
                        WHEN 'Domingo' THEN 7
                    END,
                    id
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapHorario(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener horario del usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque devuelve horarios de todos los usuarios.
     */
    @Deprecated
    public List<Horario> obtenerHorario() {
        List<Horario> lista = new ArrayList<>();

        String sql = """
                SELECT id, dia_semana, hora_inicio, hora_fin, nombre_bloque, aula
                FROM horario
                ORDER BY
                    hora_inicio,
                    CASE dia_semana
                        WHEN 'Lunes' THEN 1
                        WHEN 'Martes' THEN 2
                        WHEN 'Miercoles' THEN 3
                        WHEN 'Jueves' THEN 4
                        WHEN 'Viernes' THEN 5
                        WHEN 'Sabado' THEN 6
                        WHEN 'Domingo' THEN 7
                    END,
                    id
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapHorario(rs));
            }

        } catch (Exception e) {
            System.err.println("Error al obtener horario sin usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * INSERTAR HORARIO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean insertarHorario(String diaSemana,
                                   LocalTime horaInicio,
                                   LocalTime horaFin,
                                   String nombreBloque,
                                   String aula,
                                   int idUsuario) {
        if (!datosHorarioValidos(diaSemana, horaInicio, horaFin, nombreBloque) || idUsuario <= 0) {
            return false;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO horario (dia_semana, hora_inicio, hora_fin, nombre_bloque, aula, id_usuario)
            VALUES (?, ?, ?, ?, ?, ?)
            """ : """
                INSERT INTO horario (dia_semana, hora_inicio, hora_fin, nombre_bloque, aula, id_usuario)
                VALUES (?::dias_semana, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarDia(diaSemana));
            ps.setTime(2, Time.valueOf(horaInicio));
            ps.setTime(3, Time.valueOf(horaFin));
            ps.setString(4, nombreBloque.trim());
            ps.setString(5, limpiarTexto(aula));
            ps.setInt(6, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al insertar horario: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarBloqueHorario(int idBloque, int idUsuario) {
        if (idBloque <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = """
            DELETE FROM horario
            WHERE id = ?
              AND id_usuario = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idBloque);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar bloque del horario: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * Ya no recomendado porque falta id_usuario.
     */
    @Deprecated
    public boolean insertarHorario(String diaSemana,
                                   LocalTime horaInicio,
                                   LocalTime horaFin,
                                   String nombreBloque,
                                   String aula) {
        System.err.println("insertarHorario(...) sin idUsuario está obsoleto. Usa insertarHorario(..., idUsuario).");
        return false;
    }

    /*
     * =========================================================
     * ACTUALIZAR HORARIO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarHorario(int id,
                                     String nombreBloque,
                                     String aula,
                                     LocalTime horaInicio,
                                     LocalTime horaFin,
                                     int idUsuario) {
        if (id <= 0 || idUsuario <= 0 || nombreBloque == null || nombreBloque.trim().isEmpty()
                || horaInicio == null || horaFin == null || !horaFin.isAfter(horaInicio)) {
            return false;
        }

        String sql = """
                UPDATE horario
                SET nombre_bloque = ?,
                    aula = ?,
                    hora_inicio = ?,
                    hora_fin = ?
                WHERE id = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nombreBloque.trim());
            ps.setString(2, limpiarTexto(aula));
            ps.setTime(3, Time.valueOf(horaInicio));
            ps.setTime(4, Time.valueOf(horaFin));
            ps.setInt(5, id);
            ps.setInt(6, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar horario: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede actualizar horarios de otro usuario.
     */
    @Deprecated
    public boolean actualizarHorario(int id,
                                     String nombreBloque,
                                     String aula,
                                     LocalTime horaInicio,
                                     LocalTime horaFin) {
        if (id <= 0 || nombreBloque == null || nombreBloque.trim().isEmpty()
                || horaInicio == null || horaFin == null || !horaFin.isAfter(horaInicio)) {
            return false;
        }

        String sql = """
                UPDATE horario
                SET nombre_bloque = ?,
                    aula = ?,
                    hora_inicio = ?,
                    hora_fin = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nombreBloque.trim());
            ps.setString(2, limpiarTexto(aula));
            ps.setTime(3, Time.valueOf(horaInicio));
            ps.setTime(4, Time.valueOf(horaFin));
            ps.setInt(5, id);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar horario sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ACTUALIZAR TRAMO - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarTramoAsignaturas(LocalTime horaInicioAnterior,
                                              LocalTime horaFinAnterior,
                                              LocalTime horaInicioNueva,
                                              LocalTime horaFinNueva,
                                              int idUsuario) {
        if (horaInicioAnterior == null || horaFinAnterior == null
                || horaInicioNueva == null || horaFinNueva == null
                || !horaFinNueva.isAfter(horaInicioNueva)
                || idUsuario <= 0) {
            return false;
        }

        String sql = """
                UPDATE horario
                SET hora_inicio = ?,
                    hora_fin = ?
                WHERE hora_inicio = ?
                  AND hora_fin = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTime(1, Time.valueOf(horaInicioNueva));
            ps.setTime(2, Time.valueOf(horaFinNueva));
            ps.setTime(3, Time.valueOf(horaInicioAnterior));
            ps.setTime(4, Time.valueOf(horaFinAnterior));
            ps.setInt(5, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar tramo horario: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede modificar horarios de todos los usuarios.
     */
    @Deprecated
    public boolean actualizarTramoAsignaturas(LocalTime horaInicioAnterior,
                                              LocalTime horaFinAnterior,
                                              LocalTime horaInicioNueva,
                                              LocalTime horaFinNueva) {
        System.err.println("actualizarTramoAsignaturas(...) sin idUsuario está obsoleto. Usa actualizarTramoAsignaturas(..., idUsuario).");
        return false;
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private Horario mapHorario(ResultSet rs) throws Exception {
        return new Horario(
                rs.getInt("id"),
                rs.getString("dia_semana"),
                rs.getTime("hora_inicio").toLocalTime(),
                rs.getTime("hora_fin").toLocalTime(),
                rs.getString("nombre_bloque"),
                rs.getString("aula")
        );
    }

    private boolean datosHorarioValidos(String diaSemana,
                                        LocalTime horaInicio,
                                        LocalTime horaFin,
                                        String nombreBloque) {
        return diaSemana != null
                && !diaSemana.trim().isEmpty()
                && horaInicio != null
                && horaFin != null
                && horaFin.isAfter(horaInicio)
                && nombreBloque != null
                && !nombreBloque.trim().isEmpty();
    }

    private String limpiarTexto(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private String normalizarDia(String diaSemana) {
        if (diaSemana == null) {
            return "";
        }

        return diaSemana.trim();
    }

    public boolean eliminarHorario(int idHorario, int idUsuario) {
        if (idHorario <= 0 || idUsuario <= 0) {
            return false;
        }

        String sql = """
            DELETE FROM horario
            WHERE id = ?
              AND id_usuario = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idHorario);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar bloque horario: " + e.getMessage());
            return false;
        }
    }
}