package com.example.takeanote;

import com.example.takeanote.dao.AsignaturaDAO;
import com.example.takeanote.dao.CalculadoraDAO;
import com.example.takeanote.dao.DocumentoDAO;
import com.example.takeanote.dao.calendario.CalendarioDAO;
import com.example.takeanote.dao.chat.ChatDAO;
import com.example.takeanote.dao.chat.SalaActividadDAO;
import com.example.takeanote.dao.chat.SalasEstudioDAO;
import com.example.takeanote.dao.home.HorarioDAO;
import com.example.takeanote.dao.home.TareaDAO;
import com.example.takeanote.model.User;
import com.example.takeanote.model.calendario.Calendario;
import com.example.takeanote.service.AuthService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DemoModeTest {

    @BeforeAll
    static void enableDemoMode() {
        System.setProperty("takeanote.demo", "true");
    }

    @Test
    @Order(1)
    void acceptsOnlyThePublicDemoCredentials() throws Exception {
        AuthService authService = new AuthService();

        User demoUser = authService.login(DemoMode.EMAIL, DemoMode.PASSWORD);

        assertNotNull(demoUser);
        assertEquals(1, demoUser.getId());
        assertEquals("Demo TakeANote", demoUser.getNombre());
        assertNull(authService.login(DemoMode.EMAIL, "incorrecta"));
    }

    @Test
    @Order(2)
    void initializesFictionalDataForMainSections() {
        assertEquals(3, new AsignaturaDAO().obtenerAsignaturas(1).size());
        assertEquals(3, new TareaDAO().obtenerTareas(1).size());
        assertEquals(3, new HorarioDAO().obtenerHorario(1).size());
        assertEquals(2, new CalendarioDAO()
                .obtenerEventosEntreFechas(LocalDate.now(), LocalDate.now().plusDays(14), 1)
                .values()
                .stream()
                .mapToInt(java.util.List::size)
                .sum());
        assertEquals(2, new ChatDAO().obtenerMensajesPorSala("DEMO01").size());
        assertTrue(new SalasEstudioDAO().usuarioPerteneceASala("DEMO01", 1));
        assertEquals(1, new SalasEstudioDAO().obtenerSalasDeUsuario(1).size());
        assertEquals(1, new TareaDAO().obtenerTareasConRecordatorio24hPendiente(1).size());
    }

    @Test
    @Order(3)
    void supportsTemporaryEditsAcrossDemoFeatures() {
        AsignaturaDAO asignaturaDAO = new AsignaturaDAO();
        var subject = asignaturaDAO.crearAsignatura("Biología demo", 1);
        assertNotNull(subject);

        assertTrue(new HorarioDAO().insertarHorario(
                "Jueves", LocalTime.of(13, 0), LocalTime.of(14, 0), "Biología demo", "Aula demo", 1));
        TareaDAO tareaDAO = new TareaDAO();
        assertTrue(tareaDAO.insertarTarea(
                "Repaso demo", "Media", LocalDate.now().plusDays(2), LocalDate.now().plusDays(2),
                "Pendiente", subject.getId(), 1));
        var temporaryTask = tareaDAO.obtenerPorAsignatura(subject.getId(), 1).getFirst();
        assertTrue(tareaDAO.actualizarEstadoTarea(temporaryTask.getId(), "Completada", 1));
        assertTrue(tareaDAO.eliminarTarea(temporaryTask.getId(), 1));
        assertTrue(new CalendarioDAO().guardarCalendario(
                new Calendario("Evento demo", LocalDate.now().plusDays(2), LocalTime.of(15, 0), "Temporal"), 1));
        CalculadoraDAO calculadoraDAO = new CalculadoraDAO();
        assertTrue(calculadoraDAO.insertarNuevoRA(subject.getId(), 1, "Prueba demo", 20, 8, 1.6));
        var temporaryGrade = calculadoraDAO.obtenerNotasPorAsignatura(subject.getId(), 1).getFirst();
        assertTrue(calculadoraDAO.actualizarRA(
            temporaryGrade.getId(), subject.getId(), 1, "Prueba modificada", 20, 9, 1.8));
        assertTrue(calculadoraDAO.eliminarRA(temporaryGrade.getId(), subject.getId(), 1));

        SalasEstudioDAO salasDAO = new SalasEstudioDAO();
        assertTrue(salasDAO.crearSala("TEMP01", "Sala temporal", 1));
        assertTrue(salasDAO.agregarParticipante("TEMP01", 1));

        ChatDAO chatDAO = new ChatDAO();
        chatDAO.marcarMensajeComoVisto(1, 1);
        chatDAO.marcarMensajesSalaComoVistos("DEMO01", 1);
        SalaActividadDAO actividadDAO = new SalaActividadDAO();
        assertTrue(actividadDAO.registrarActividad("DEMO01", 1));
        assertEquals(1, actividadDAO.contarMiembrosOnline("DEMO01"));
        assertTrue(new DocumentoDAO().guardarArchivo("demo.txt", "text/plain", new byte[]{1, 2, 3}, "DEMO01", 1) > 0);
    }

    @Test
    @Order(4)
    void loadsSpanishTranslationsAsUtf8() {
        ResourceBundle bundle = ResourceBundle.getBundle(
                "com.example.takeanote.i18n.messages",
                new Locale("es", "ES")
        );

        assertEquals("Iniciar sesión", bundle.getString("login.title"));
        assertEquals("Correo electrónico", bundle.getString("login.email"));
        assertEquals("Contraseña", bundle.getString("login.password"));
    }
}
