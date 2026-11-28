package com.example.takeanote.service;

import com.example.takeanote.dao.home.TareaDAO;
import com.example.takeanote.model.home.Tarea;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Servicio que revisa tareas próximas a vencer y envía recordatorios por correo.
 */
public class RecordatorioTareasService {

    private static final RecordatorioTareasService INSTANCE = new RecordatorioTareasService();

    private final TareaDAO tareaDAO = new TareaDAO();
    private final EmailService emailService = new EmailService();

    private ScheduledExecutorService executor;
    private boolean iniciado = false;

    private RecordatorioTareasService() {
    }

    public static RecordatorioTareasService getInstance() {
        return INSTANCE;
    }

    public synchronized void iniciar(int idUsuario) {
        if (iniciado || idUsuario <= 0) {
            return;
        }

        iniciado = true;

        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "takeanote-recordatorios-tareas");
            thread.setDaemon(true);
            return thread;
        });

        executor.execute(() -> revisarTareas(idUsuario));

        executor.scheduleWithFixedDelay(
                () -> revisarTareas(idUsuario),
                30,
                30,
                TimeUnit.MINUTES
        );

        System.out.println("Servicio de recordatorios de tareas iniciado.");
    }

    public synchronized void detener() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }

        iniciado = false;
    }

    private void revisarTareas(int idUsuario) {
        try {
            List<Tarea> tareas = tareaDAO.obtenerTareasConRecordatorio24hPendiente(idUsuario);

            System.out.println("Tareas con recordatorio 24h pendiente: " + tareas.size());

            for (Tarea tarea : tareas) {
                try {
                    if (tarea.getCorreo() == null || tarea.getCorreo().isBlank()) {
                        System.err.println("La tarea no tiene correo asociado: " + tarea.getTipo());
                        continue;
                    }

                    emailService.enviarRecordatorioTarea(tarea);

                    boolean marcada = tareaDAO.marcarRecordatorio24hEnviado(tarea.getId(), idUsuario);

                    if (marcada) {
                        System.out.println("Recordatorio enviado y marcado para tarea: " + tarea.getTipo());
                    } else {
                        System.err.println("El correo se envió, pero no se pudo marcar la tarea: " + tarea.getId());
                    }

                } catch (Exception e) {
                    System.err.println("No se pudo enviar el recordatorio de la tarea: " + tarea.getTipo());
                    e.printStackTrace();
                }
            }

        } catch (Exception e) {
            System.err.println("Error revisando recordatorios de tareas.");
            e.printStackTrace();
        }
    }
}