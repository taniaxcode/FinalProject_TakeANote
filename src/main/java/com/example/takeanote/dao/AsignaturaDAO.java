package com.example.takeanote.dao;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.asignatura.Asignatura;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AsignaturaDAO {

    /*
     * =========================================================
     * OBTENER ASIGNATURAS DEL USUARIO
     * =========================================================
     */

    public List<Asignatura> obtenerAsignaturas(int idUsuario) {
        List<Asignatura> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT id, nombre
                FROM asignatura
                WHERE id_usuario = ?
                ORDER BY nombre ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapAsignatura(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener asignaturas del usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * BUSCAR POR NOMBRE - SEGURO POR USUARIO
     * =========================================================
     */

    public Asignatura buscarPorNombre(String nombre, int idUsuario) {
        if (nombre == null || nombre.trim().isEmpty() || idUsuario <= 0) {
            return null;
        }

        String sql = """
                SELECT id, nombre
                FROM asignatura
                WHERE LOWER(nombre) = LOWER(?)
                  AND id_usuario = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nombre.trim());
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAsignatura(rs);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al buscar asignatura por nombre: " + e.getMessage());
        }

        return null;
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque busca entre usuarios distintos.
     */
    @Deprecated
    public Asignatura buscarPorNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return null;
        }

        String sql = """
                SELECT id, nombre
                FROM asignatura
                WHERE LOWER(nombre) = LOWER(?)
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nombre.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAsignatura(rs);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al buscar asignatura sin usuario: " + e.getMessage());
        }

        return null;
    }

    /*
     * =========================================================
     * CREAR ASIGNATURA - SEGURO POR USUARIO
     * =========================================================
     */

    public Asignatura crearAsignatura(String nombre, int idUsuario) {
        if (nombre == null || nombre.trim().isEmpty() || idUsuario <= 0) {
            return null;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO asignatura (nombre, id_usuario)
            VALUES (?, ?)
            """ : """
                INSERT INTO asignatura (nombre, id_usuario)
                VALUES (?, ?)
                RETURNING id, nombre
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = DatabaseConnection.isDemoMode()
                 ? conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                 : conn.prepareStatement(sql)) {

            ps.setString(1, nombre.trim());
            ps.setInt(2, idUsuario);

            if (DatabaseConnection.isDemoMode()) {
                if (ps.executeUpdate() > 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            return new Asignatura(keys.getInt(1), nombre.trim());
                        }
                    }
                }
                return null;
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAsignatura(rs);
                }
            }

        } catch (Exception e) {
            System.err.println("Error al crear asignatura: " + e.getMessage());
        }

        return null;
    }

    /*
     * Método antiguo de compatibilidad.
     * Ya no recomendado porque la tabla asignatura necesita id_usuario.
     */
    @Deprecated
    public Asignatura crearAsignatura(String nombre) {
        System.err.println("crearAsignatura(nombre) está obsoleto. Usa crearAsignatura(nombre, idUsuario).");
        return null;
    }

    /*
     * =========================================================
     * OBTENER O CREAR - SEGURO POR USUARIO
     * =========================================================
     */

    public Asignatura obtenerOCrear(String nombre, int idUsuario) {
        if (nombre == null || nombre.trim().isEmpty() || idUsuario <= 0) {
            return null;
        }

        Asignatura existente = buscarPorNombre(nombre, idUsuario);

        if (existente != null) {
            return existente;
        }

        return crearAsignatura(nombre, idUsuario);
    }

    /*
     * Método antiguo de compatibilidad.
     */
    @Deprecated
    public Asignatura obtenerOCrear(String nombre) {
        System.err.println("obtenerOCrear(nombre) está obsoleto. Usa obtenerOCrear(nombre, idUsuario).");
        return null;
    }

    /*
     * =========================================================
     * ACTUALIZAR NOMBRE - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean actualizarNombreAsignatura(int idAsignatura, String nuevoNombre, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0 || nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            return false;
        }

        String sql = """
                UPDATE asignatura
                SET nombre = ?
                WHERE id = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevoNombre.trim());
            ps.setInt(2, idAsignatura);
            ps.setInt(3, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar asignatura: " + e.getMessage());
            return false;
        }
    }

    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede actualizar asignaturas de otro usuario.
     */
    @Deprecated
    public boolean actualizarNombreAsignatura(int idAsignatura, String nuevoNombre) {
        if (idAsignatura <= 0 || nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            return false;
        }

        String sql = """
                UPDATE asignatura
                SET nombre = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevoNombre.trim());
            ps.setInt(2, idAsignatura);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al actualizar asignatura sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * ELIMINAR ASIGNATURA - SEGURO POR USUARIO
     * =========================================================
     */

    public boolean eliminarAsignatura(int idAsignatura, int idUsuario) {
        if (idAsignatura <= 0 || idUsuario <= 0) {
            return false;
        }

        String comprobarPropiedad = """
            SELECT 1
            FROM asignatura
            WHERE id = ?
              AND id_usuario = ?
            LIMIT 1
            """;

        String eliminarTareas = """
            DELETE FROM tarea
            WHERE id_asignatura = ?
            """;

        String eliminarAsignatura = """
            DELETE FROM asignatura
            WHERE id = ?
              AND id_usuario = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (
                    PreparedStatement psComprobar = conn.prepareStatement(comprobarPropiedad);
                    PreparedStatement psTareas = conn.prepareStatement(eliminarTareas);
                    PreparedStatement psAsignatura = conn.prepareStatement(eliminarAsignatura)
            ) {
                psComprobar.setInt(1, idAsignatura);
                psComprobar.setInt(2, idUsuario);

                try (ResultSet rs = psComprobar.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                }

                psTareas.setInt(1, idAsignatura);
                psTareas.executeUpdate();

                psAsignatura.setInt(1, idAsignatura);
                psAsignatura.setInt(2, idUsuario);

                boolean eliminada = psAsignatura.executeUpdate() > 0;

                if (eliminada) {
                    conn.commit();
                    return true;
                }

                conn.rollback();
                return false;

            } catch (Exception e) {
                conn.rollback();
                System.err.println("Error al eliminar asignatura con dependencias: " + e.getMessage());
                return false;
            }

        } catch (Exception e) {
            System.err.println("Error de conexión al eliminar asignatura: " + e.getMessage());
            return false;
        }
    }
    /*
     * Método antiguo de compatibilidad.
     * No recomendado porque puede borrar asignaturas de otro usuario.
     */
    @Deprecated
    public boolean eliminarAsignatura(int idAsignatura) {
        if (idAsignatura <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM asignatura
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idAsignatura);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al eliminar asignatura sin usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * VALIDACIÓN
     * =========================================================
     */

    public boolean perteneceAUsuario(int idAsignatura, int idUsuario) {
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
            System.err.println("Error comprobando asignatura del usuario: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private Asignatura mapAsignatura(ResultSet rs) throws Exception {
        return new Asignatura(
                rs.getInt("id"),
                rs.getString("nombre")
        );
    }
}