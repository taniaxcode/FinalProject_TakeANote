package com.example.takeanote.dao.chat;

import com.example.takeanote.DatabaseConnection;
import com.example.takeanote.model.chat.Mensaje;
import com.example.takeanote.model.chat.MensajeHome;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ChatDAO {

    /*
     * =========================================================
     * MENSAJES DE UNA SALA
     * =========================================================
     */

    public List<Mensaje> obtenerMensajesPorSala(String idSala) {
        List<Mensaje> lista = new ArrayList<>();

        if (idSala == null || idSala.trim().isEmpty()) {
            return lista;
        }

        String sql = """
                SELECT id, remitente, contenido, fecha_envio
                FROM chat_mensaje
                WHERE id_sala = ?
                ORDER BY fecha_envio ASC, id ASC
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalizarSala(idSala));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Mensaje(
                            rs.getInt("id"),
                            rs.getString("remitente"),
                            rs.getString("contenido"),
                            rs.getTimestamp("fecha_envio")
                    ));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener mensajes de sala: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * ENVIAR MENSAJE
     * =========================================================
     */

    public boolean enviarMensaje(Mensaje mensaje, String idSala) {
        if (mensaje == null || idSala == null || idSala.trim().isEmpty()) {
            return false;
        }

        String remitente = mensaje.getRemitente() == null ? "" : mensaje.getRemitente().trim();
        String contenido = mensaje.getContenido() == null ? "" : mensaje.getContenido().trim();

        if (remitente.isEmpty() || contenido.isEmpty()) {
            return false;
        }

        String sql = """
                INSERT INTO chat_mensaje (remitente, contenido, id_sala)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, remitente);
            ps.setString(2, contenido);
            ps.setString(3, normalizarSala(idSala));

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            System.err.println("Error al enviar mensaje: " + e.getMessage());
            return false;
        }
    }

    /*
     * =========================================================
     * HOME - ÚLTIMOS MENSAJES DE MIS SALAS
     * =========================================================
     */

    public List<MensajeHome> obtenerUltimosMensajesHome(int idUsuario, int limite) {
        List<MensajeHome> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT
                    cm.id_sala,
                    se.titulo AS titulo_sala,
                    cm.remitente,
                    cm.contenido,
                    cm.fecha_envio
                FROM chat_mensaje cm
                INNER JOIN sala_estudio se
                    ON se.id = cm.id_sala
                INNER JOIN sala_participante sp
                    ON sp.sala_id = se.id
                   AND sp.usuario_id = ?
                ORDER BY cm.fecha_envio DESC, cm.id DESC
                LIMIT ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setInt(2, normalizarLimite(limite));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapMensajeHome(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener últimos mensajes para Home: " + e.getMessage());
        }

        return lista;
    }

    /*
     * Método de compatibilidad.
     * Si alguna parte vieja del código llama obtenerUltimosMensajesHome(limite),
     * no romperá, pero no debe usarse para salas privadas.
     */
    public List<MensajeHome> obtenerUltimosMensajesHome(int limite) {
        List<MensajeHome> lista = new ArrayList<>();

        String sql = """
                SELECT
                    cm.id_sala,
                    se.titulo AS titulo_sala,
                    cm.remitente,
                    cm.contenido,
                    cm.fecha_envio
                FROM chat_mensaje cm
                INNER JOIN sala_estudio se
                    ON se.id = cm.id_sala
                ORDER BY cm.fecha_envio DESC, cm.id DESC
                LIMIT ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, normalizarLimite(limite));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapMensajeHome(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener últimos mensajes globales para Home: " + e.getMessage());
        }

        return lista;
    }

    /*
     * =========================================================
     * HOME - MENSAJES NO LEÍDOS
     * =========================================================
     *
     * Importante:
     * - Solo mira salas donde el usuario participa.
     * - Ignora mensajes que ya están en chat_mensaje_visto.
     * - Opcionalmente ignora mensajes enviados por el propio usuario si remitente coincide.
     */

    public List<MensajeHome> obtenerMensajesNoLeidosHome(int idUsuario, int limite) {
        List<MensajeHome> lista = new ArrayList<>();

        if (idUsuario <= 0) {
            return lista;
        }

        String sql = """
                SELECT
                    cm.id_sala,
                    se.titulo AS titulo_sala,
                    cm.remitente,
                    cm.contenido,
                    cm.fecha_envio
                FROM chat_mensaje cm
                INNER JOIN sala_estudio se
                    ON se.id = cm.id_sala
                INNER JOIN sala_participante sp
                    ON sp.sala_id = se.id
                   AND sp.usuario_id = ?
                LEFT JOIN chat_mensaje_visto cmv
                    ON cmv.id_mensaje = cm.id
                   AND cmv.id_usuario = ?
                WHERE cmv.id_mensaje IS NULL
                ORDER BY cm.fecha_envio DESC, cm.id DESC
                LIMIT ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setInt(2, idUsuario);
            ps.setInt(3, normalizarLimite(limite));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapMensajeHome(rs));
                }
            }

        } catch (Exception e) {
            System.err.println("Error al obtener mensajes no leídos para Home: " + e.getMessage());
        }

        return lista;
    }

    public int contarMensajesNoLeidosHome(int idUsuario) {
        if (idUsuario <= 0) {
            return 0;
        }

        String sql = """
                SELECT COUNT(*) AS total
                FROM chat_mensaje cm
                INNER JOIN sala_estudio se
                    ON se.id = cm.id_sala
                INNER JOIN sala_participante sp
                    ON sp.sala_id = se.id
                   AND sp.usuario_id = ?
                LEFT JOIN chat_mensaje_visto cmv
                    ON cmv.id_mensaje = cm.id
                   AND cmv.id_usuario = ?
                WHERE cmv.id_mensaje IS NULL
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total");
                }
            }

        } catch (Exception e) {
            System.err.println("Error al contar mensajes no leídos: " + e.getMessage());
        }

        return 0;
    }

    /*
     * =========================================================
     * MARCAR COMO VISTOS
     * =========================================================
     */

    public void marcarMensajesSalaComoVistos(String idSala, int idUsuario) {
        if (idSala == null || idSala.trim().isEmpty() || idUsuario <= 0) {
            return;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO chat_mensaje_visto (id_mensaje, id_usuario)
            SELECT cm.id, ?
            FROM chat_mensaje cm
            INNER JOIN sala_participante sp
                ON sp.sala_id = cm.id_sala
               AND sp.usuario_id = ?
            WHERE cm.id_sala = ?
              AND NOT EXISTS (
                  SELECT 1 FROM chat_mensaje_visto cmv
                  WHERE cmv.id_mensaje = cm.id AND cmv.id_usuario = ?
              )
            """ : """
                INSERT INTO chat_mensaje_visto (id_mensaje, id_usuario)
                SELECT cm.id, ?
                FROM chat_mensaje cm
                INNER JOIN sala_participante sp
                    ON sp.sala_id = cm.id_sala
                   AND sp.usuario_id = ?
                WHERE cm.id_sala = ?
                ON CONFLICT (id_mensaje, id_usuario) DO NOTHING
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);
            ps.setInt(2, idUsuario);
            ps.setString(3, normalizarSala(idSala));
            if (DatabaseConnection.isDemoMode()) {
                ps.setInt(4, idUsuario);
            }

            ps.executeUpdate();

        } catch (Exception e) {
            System.err.println("Error al marcar mensajes como vistos: " + e.getMessage());
        }
    }

    public void marcarMensajeComoVisto(int idMensaje, int idUsuario) {
        if (idMensaje <= 0 || idUsuario <= 0) {
            return;
        }

        String sql = DatabaseConnection.isDemoMode() ? """
            INSERT INTO chat_mensaje_visto (id_mensaje, id_usuario)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM chat_mensaje_visto WHERE id_mensaje = ? AND id_usuario = ?
            )
            """ : """
                INSERT INTO chat_mensaje_visto (id_mensaje, id_usuario)
                VALUES (?, ?)
                ON CONFLICT (id_mensaje, id_usuario) DO NOTHING
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idMensaje);
            ps.setInt(2, idUsuario);
            if (DatabaseConnection.isDemoMode()) {
                ps.setInt(3, idMensaje);
                ps.setInt(4, idUsuario);
            }

            ps.executeUpdate();

        } catch (Exception e) {
            System.err.println("Error al marcar mensaje como visto: " + e.getMessage());
        }
    }

    /*
     * =========================================================
     * AUXILIARES
     * =========================================================
     */

    private MensajeHome mapMensajeHome(ResultSet rs) throws Exception {
        String idSala = rs.getString("id_sala");
        String tituloSala = rs.getString("titulo_sala");
        String remitente = rs.getString("remitente");
        String contenido = rs.getString("contenido");
        Timestamp fechaEnvio = rs.getTimestamp("fecha_envio");

        return new MensajeHome(
                idSala,
                tituloSala,
                remitente,
                contenido,
                fechaEnvio
        );
    }

    private String normalizarSala(String idSala) {
        return idSala == null ? "" : idSala.trim().toUpperCase();
    }

    private int normalizarLimite(int limite) {
        if (limite <= 0) {
            return 3;
        }

        return Math.min(limite, 20);
    }
}