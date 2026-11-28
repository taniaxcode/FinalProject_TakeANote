package com.example.takeanote.dao.chat;

import com.example.takeanote.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SalasEstudioDAO {

    /*
     * =========================================================
     * CREAR SALA PRIVADA
     * =========================================================
     */

    public boolean crearSala(String idPersonalizado, String titulo, int idUsuarioCreador) {
        String insertSala = """
                INSERT INTO sala_estudio (id, titulo, estado, id_usuario)
                VALUES (?, ?, 'desconectado', ?)
                """;

        String insertParticipante = DatabaseConnection.isDemoMode() ? """
            INSERT INTO sala_participante (sala_id, usuario_id)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM sala_participante WHERE sala_id = ? AND usuario_id = ?
            )
            """ : """
                INSERT INTO sala_participante (sala_id, usuario_id)
                VALUES (?, ?)
                ON CONFLICT (sala_id, usuario_id) DO NOTHING
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement psSala = conn.prepareStatement(insertSala);
                 PreparedStatement psParticipante = conn.prepareStatement(insertParticipante)) {

                psSala.setString(1, normalizarCodigoSala(idPersonalizado));
                psSala.setString(2, titulo.trim());
                psSala.setInt(3, idUsuarioCreador);
                psSala.executeUpdate();

                psParticipante.setString(1, normalizarCodigoSala(idPersonalizado));
                psParticipante.setInt(2, idUsuarioCreador);
                if (DatabaseConnection.isDemoMode()) {
                    psParticipante.setString(3, normalizarCodigoSala(idPersonalizado));
                    psParticipante.setInt(4, idUsuarioCreador);
                }
                psParticipante.executeUpdate();

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("Error al crear sala: " + e.getMessage());
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error de conexión al crear sala: " + e.getMessage());
            return false;
        }
    }

    /*
     * Variante opcional por si más adelante quieres vincular sala a asignatura.
     * Si no la usas ahora, no pasa nada.
     */
    public boolean crearSala(String idPersonalizado, String titulo, int idUsuarioCreador, Integer idAsignatura) {
        String insertSala = """
                INSERT INTO sala_estudio (id, titulo, estado, id_usuario, id_asignatura)
                VALUES (?, ?, 'desconectado', ?, ?)
                """;

        String insertParticipante = DatabaseConnection.isDemoMode() ? """
            INSERT INTO sala_participante (sala_id, usuario_id)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM sala_participante WHERE sala_id = ? AND usuario_id = ?
            )
            """ : """
                INSERT INTO sala_participante (sala_id, usuario_id)
                VALUES (?, ?)
                ON CONFLICT (sala_id, usuario_id) DO NOTHING
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement psSala = conn.prepareStatement(insertSala);
                 PreparedStatement psParticipante = conn.prepareStatement(insertParticipante)) {

                psSala.setString(1, normalizarCodigoSala(idPersonalizado));
                psSala.setString(2, titulo.trim());
                psSala.setInt(3, idUsuarioCreador);

                if (idAsignatura == null) {
                    psSala.setNull(4, Types.INTEGER);
                } else {
                    psSala.setInt(4, idAsignatura);
                }

                psSala.executeUpdate();

                psParticipante.setString(1, normalizarCodigoSala(idPersonalizado));
                psParticipante.setInt(2, idUsuarioCreador);
                if (DatabaseConnection.isDemoMode()) {
                    psParticipante.setString(3, normalizarCodigoSala(idPersonalizado));
                    psParticipante.setInt(4, idUsuarioCreador);
                }
                psParticipante.executeUpdate();

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("Error al crear sala con asignatura: " + e.getMessage());
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error de conexión al crear sala con asignatura: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * OBTENER SALAS PRIVADAS DEL USUARIO
     * =========================================================
     */

    public List<SalaEstudio> obtenerSalasDeUsuario(int idUsuario) {
        List<SalaEstudio> lista = new ArrayList<>();

        String sql = """
                SELECT DISTINCT
                    se.id,
                    se.titulo,
                    se.estado,
                    se.id_usuario,
                    se.id_asignatura,
                    COUNT(sp2.usuario_id) AS total_participantes
                FROM sala_estudio se
                INNER JOIN sala_participante sp
                    ON sp.sala_id = se.id
                LEFT JOIN sala_participante sp2
                    ON sp2.sala_id = se.id
                WHERE sp.usuario_id = ?
                GROUP BY se.id, se.titulo, se.estado, se.id_usuario, se.id_asignatura
                ORDER BY se.titulo ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapSala(rs));
                }
            }

        } catch (SQLException e) {
            System.err.println("Error al obtener salas del usuario: " + e.getMessage());
        }

        return lista;
    }

    /*
     * Método de compatibilidad.
     * OJO: no es el ideal para salas privadas, pero lo dejamos para evitar errores
     * si alguna parte vieja del código todavía llama a obtenerTodasLasSalas().
     */
    public List<SalaEstudio> obtenerTodasLasSalas() {
        List<SalaEstudio> lista = new ArrayList<>();

        String sql = """
                SELECT
                    se.id,
                    se.titulo,
                    se.estado,
                    se.id_usuario,
                    se.id_asignatura,
                    COUNT(sp.usuario_id) AS total_participantes
                FROM sala_estudio se
                LEFT JOIN sala_participante sp
                    ON sp.sala_id = se.id
                GROUP BY se.id, se.titulo, se.estado, se.id_usuario, se.id_asignatura
                ORDER BY se.titulo ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapSala(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error al obtener todas las salas: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * BUSCAR SALA
     * =========================================================
     */

    public SalaEstudio buscarPorId(String idBuscado) {
        String sql = """
                SELECT
                    se.id,
                    se.titulo,
                    se.estado,
                    se.id_usuario,
                    se.id_asignatura,
                    COUNT(sp.usuario_id) AS total_participantes
                FROM sala_estudio se
                LEFT JOIN sala_participante sp
                    ON sp.sala_id = se.id
                WHERE se.id = ?
                GROUP BY se.id, se.titulo, se.estado, se.id_usuario, se.id_asignatura
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(idBuscado));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapSala(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("Error al buscar sala por ID: " + e.getMessage());
        }

        return null;
    }

    public SalaEstudio buscarPorIdParaUsuario(String idBuscado, int idUsuario) {
        String sql = """
                SELECT
                    se.id,
                    se.titulo,
                    se.estado,
                    se.id_usuario,
                    se.id_asignatura,
                    COUNT(sp2.usuario_id) AS total_participantes
                FROM sala_estudio se
                INNER JOIN sala_participante sp
                    ON sp.sala_id = se.id
                LEFT JOIN sala_participante sp2
                    ON sp2.sala_id = se.id
                WHERE se.id = ?
                  AND sp.usuario_id = ?
                GROUP BY se.id, se.titulo, se.estado, se.id_usuario, se.id_asignatura
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(idBuscado));
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapSala(rs);
                }
            }

        } catch (SQLException e) {
            System.err.println("Error al buscar sala para usuario: " + e.getMessage());
        }

        return null;
    }

    public boolean usuarioPerteneceASala(String salaId, int usuarioId) {
        String sql = """
                SELECT 1
                FROM sala_participante
                WHERE sala_id = ?
                  AND usuario_id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(salaId));
            ps.setInt(2, usuarioId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.err.println("Error al comprobar participante de sala: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * PARTICIPANTES
     * =========================================================
     */

    public boolean agregarParticipante(String salaId, int usuarioId) {
        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO sala_participante (sala_id, usuario_id)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM sala_participante WHERE sala_id = ? AND usuario_id = ?
            )
            """ : """
                INSERT INTO sala_participante (sala_id, usuario_id)
                VALUES (?, ?)
                ON CONFLICT (sala_id, usuario_id) DO NOTHING
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(salaId));
            ps.setInt(2, usuarioId);
            if (DatabaseConnection.isDemoMode()) {
                ps.setString(3, normalizarCodigoSala(salaId));
                ps.setInt(4, usuarioId);
            }

            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.err.println("Error al agregar participante: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarParticipante(String salaId, int usuarioId) {
        String sql = """
                DELETE FROM sala_participante
                WHERE sala_id = ?
                  AND usuario_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(salaId));
            ps.setInt(2, usuarioId);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error al eliminar participante: " + e.getMessage());
            return false;
        }
    }

    public int contarParticipantes(String salaId) {
        String sql = """
                SELECT COUNT(*) AS total
                FROM sala_participante
                WHERE sala_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(salaId));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error al contar participantes: " + e.getMessage());
        }

        return 0;
    }

    /*
     * =========================================================
     * ELIMINAR SALA
     * =========================================================
     */

    public boolean eliminarSala(String salaId, int idUsuarioSolicitante) {
        /*
         * Solo permitimos borrar la sala si quien lo pide es el creador.
         * Como las foreign keys tienen ON DELETE CASCADE, deberían borrarse:
         * sala_participante, sala_actividad, chat_mensaje, archivo_compartido, etc.
         */

        String sql = """
                DELETE FROM sala_estudio
                WHERE id = ?
                  AND id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarCodigoSala(salaId));
            ps.setInt(2, idUsuarioSolicitante);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Error al eliminar sala: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private SalaEstudio mapSala(ResultSet rs) throws SQLException {
        Integer idAsignatura = null;

        int rawIdAsignatura = rs.getInt("id_asignatura");
        if (!rs.wasNull()) {
            idAsignatura = rawIdAsignatura;
        }

        int totalParticipantes = 0;

        try {
            totalParticipantes = rs.getInt("total_participantes");
        } catch (SQLException ignored) {
            // Por compatibilidad si alguna consulta no trae esa columna.
        }

        return new SalaEstudio(
                rs.getString("id"),
                rs.getString("titulo"),
                rs.getString("estado"),
                rs.getInt("id_usuario"),
                idAsignatura,
                totalParticipantes
        );
    }

    private String normalizarCodigoSala(String codigo) {
        if (codigo == null) {
            return "";
        }

        return codigo.trim().toUpperCase();
    }

    /*
     * =========================================================
     * MODELO INTERNO
     * =========================================================
     */

    public static class SalaEstudio {
        private final String id;
        private final String titulo;
        private final String estado;
        private final int idUsuarioCreador;
        private final Integer idAsignatura;
        private final int totalParticipantes;

        public SalaEstudio(String id, String titulo, String estado, int idUsuarioCreador) {
            this(id, titulo, estado, idUsuarioCreador, null, 0);
        }

        public SalaEstudio(
                String id,
                String titulo,
                String estado,
                int idUsuarioCreador,
                Integer idAsignatura,
                int totalParticipantes
        ) {
            this.id = id;
            this.titulo = titulo;
            this.estado = estado;
            this.idUsuarioCreador = idUsuarioCreador;
            this.idAsignatura = idAsignatura;
            this.totalParticipantes = totalParticipantes;
        }

        public String getId() {
            return id;
        }

        public String getTitulo() {
            return titulo;
        }

        public String getEstado() {
            return estado;
        }

        public int getIdUsuarioCreador() {
            return idUsuarioCreador;
        }

        public Integer getIdAsignatura() {
            return idAsignatura;
        }

        public int getTotalParticipantes() {
            return totalParticipantes;
        }

        public boolean esDelUsuario(int idUsuario) {
            return idUsuarioCreador == idUsuario;
        }
    }
}