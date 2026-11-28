package com.example.takeanote.service;

import com.example.takeanote.model.home.Tarea;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class EmailService {

    private final String remitente = System.getenv("TAKEANOTE_EMAIL_USERNAME");
    private final String password = System.getenv("TAKEANOTE_EMAIL_PASSWORD");
    private final String host = "smtp.gmail.com";
    private final String puerto = "587";

    public void enviarRecordatorioTarea(Tarea tarea) throws Exception {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String fechaFormateada = tarea.getFechaFinal() != null
                ? tarea.getFechaFinal().format(formatter)
                : "Sin fecha";

        String asunto = "TakeANote | La tarea \"" + tarea.getTipo() + "\" vence pronto";

        String html = """
                <html>
                <body style="margin:0; padding:0; font-family:Arial, sans-serif; background-color:#f5f7fb; color:#1f2937;">
                    <div style="max-width:600px; margin:30px auto; background:#ffffff; border-radius:14px; overflow:hidden; box-shadow:0 6px 20px rgba(0,0,0,0.08);">
                        
                        <div style="background:#111827; color:#ffffff; padding:24px 30px;">
                            <h1 style="margin:0; font-size:22px;">Recordatorio de tarea</h1>
                            <p style="margin:8px 0 0; font-size:14px; opacity:0.9;">
                                Tu tarea está a menos de 24 horas de vencer.
                            </p>
                        </div>

                        <div style="padding:30px;">
                            <p style="font-size:16px; margin-top:0;">Hola,</p>

                            <p style="font-size:15px; line-height:1.7;">
                                Te avisamos de que una de tus tareas está próxima a vencer.
                                Revísala cuanto antes para evitar que se te pase.
                            </p>

                            <div style="background:#f9fafb; border:1px solid #e5e7eb; border-radius:12px; padding:18px; margin:24px 0;">
                                <p style="margin:0 0 10px; font-size:15px;"><strong>Tarea:</strong> %s</p>
                                <p style="margin:0 0 10px; font-size:15px;"><strong>Prioridad:</strong> %s</p>
                                <p style="margin:0 0 10px; font-size:15px;"><strong>Fecha límite:</strong> %s</p>
                                <p style="margin:0; font-size:15px;"><strong>Estado actual:</strong> %s</p>
                            </div>

                            <p style="font-size:14px; line-height:1.7; color:#4b5563;">
                                Este correo ha sido generado automáticamente por <strong>TakeANote</strong>.
                            </p>
                        </div>

                        <div style="background:#f3f4f6; padding:18px 30px; font-size:12px; color:#6b7280; text-align:center;">
                            TakeANote · Recordatorio automático de tareas
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(
                escaparHtml(tarea.getTipo()),
                escaparHtml(tarea.getPrioridad()),
                escaparHtml(fechaFormateada),
                escaparHtml(tarea.getEstado())
        );

        enviarCorreoHtml(tarea.getCorreo(), asunto, html);
    }

    public void enviarCodigoVerificacion(String correoDestino, String codigo) throws Exception {
        String asunto = "TakeANote | Verifica tu correo";

        String html = """
                <html>
                <body style="font-family: Arial, sans-serif; background:#f5f7fb; padding:20px;">
                    <div style="max-width:600px; margin:auto; background:#ffffff; border-radius:12px; padding:30px; box-shadow:0 4px 14px rgba(0,0,0,0.08);">
                        <h2 style="margin-top:0;">Verificación de correo</h2>
                        <p>Hola,</p>
                        <p>Tu código de verificación para <strong>TakeANote</strong> es:</p>
                        <div style="font-size:32px; font-weight:bold; letter-spacing:4px; text-align:center; margin:25px 0; color:#111827;">
                            %s
                        </div>
                        <p>Este código caduca pronto. Si no solicitaste este correo, puedes ignorarlo.</p>
                    </div>
                </body>
                </html>
                """.formatted(escaparHtml(codigo));

        enviarCorreoHtml(correoDestino, asunto, html);
    }

    public void enviarCodigoRecuperacion(String correoDestino, String codigo) throws Exception {
        String asunto = "TakeANote | Recuperación de contraseña";

        String html = """
                <html>
                <body style="font-family: Arial, sans-serif; background:#f5f7fb; padding:20px;">
                    <div style="max-width:600px; margin:auto; background:#ffffff; border-radius:12px; padding:30px; box-shadow:0 4px 14px rgba(0,0,0,0.08);">
                        <h2 style="margin-top:0;">Recuperación de contraseña</h2>
                        <p>Hola,</p>
                        <p>Tu código para restablecer la contraseña en <strong>TakeANote</strong> es:</p>
                        <div style="font-size:32px; font-weight:bold; letter-spacing:4px; text-align:center; margin:25px 0; color:#111827;">
                            %s
                        </div>
                        <p>Si no solicitaste este cambio, ignora este mensaje.</p>
                    </div>
                </body>
                </html>
                """.formatted(escaparHtml(codigo));

        enviarCorreoHtml(correoDestino, asunto, html);
    }

    private void enviarCorreoHtml(String correoDestino, String asunto, String html) throws Exception {
        if (remitente == null || remitente.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalStateException("Set TAKEANOTE_EMAIL_USERNAME and TAKEANOTE_EMAIL_PASSWORD to send email.");
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", puerto);

        // clave para tu error PKIX
        props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remitente, password);
            }
        });

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(remitente, "TakeANote"));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(correoDestino));
        message.setSubject(asunto, "UTF-8");
        message.setContent(html, "text/html; charset=UTF-8");

        Transport.send(message);
        System.out.println("Correo enviado correctamente a: " + correoDestino);
    }
    private String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }

        return texto
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}