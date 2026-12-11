package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Estado;
import madstodolist.model.TipoSesion;
import madstodolist.service.ConfiguracionPomodoroService;
import madstodolist.service.SesionTrabajoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class SesionTrabajoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private SesionTrabajoService sesionTrabajoService;

    @Autowired
    private ConfiguracionPomodoroService configuracionPomodoroService;

    @MockBean
    private ManagerUserSession managerUserSession;

    Map<String, Long> addUsuarioTareaBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Lavar coche");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioNuevo.getId());
        ids.put("tareaId", tarea.getId());
        return ids;
    }

    private Date fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDate.of(anio, mes, dia)
                .atTime(hora, minuto)
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    @Test
    public void postSesionRegistraTiempoRealYRedirigeAlDetalle() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .param("inicio", "2026-12-09T10:00")
                        .param("fin", "2026-12-09T11:30")
                        .param("tipo", "POMODORO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(90);
    }

    @Test
    public void detalleTareaMuestraTiempoRealAcumulado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 11, 30), TipoSesion.POMODORO);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tiempo real"),
                        containsString("1 h 30 min"),
                        containsString("Sesión de trabajo")
                )));
    }

    @Test
    public void planificadorMuestraTiempoRealDelDia() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 11, 30), TipoSesion.POMODORO);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Real"),
                        containsString("1 h 30 min")
                )));
    }

    @Test
    public void postSesionDeTareaDeOtroUsuarioDevuelveNoAutorizado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long tareaId = ids.get("tareaId");

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        Long otroId = usuarioService.registrar(otro).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(otroId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .param("inicio", "2026-12-09T10:00")
                        .param("fin", "2026-12-09T11:00")
                        .param("tipo", "POMODORO"))
                .andExpect(status().isUnauthorized());

        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isZero();
    }

    @Test
    public void tiempoRealSeMantieneAlRecargar() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 11, 30), TipoSesion.POMODORO);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(containsString("1 h 30 min")));

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(containsString("1 h 30 min")));
    }

    @Test
    public void postSesionConDuracionRealGuardaElTiempoTrabajado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .param("inicio", "2026-12-09T10:00")
                        .param("fin", "2026-12-09T11:00")
                        .param("tipo", "TIEMPO_ESTIMADO")
                        .param("duracionMinutos", "25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(25);
    }

    @Test
    public void concentracionMuestraTemporizadorYBotones() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 90, true);
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 9, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isOk())
                .andExpect(view().name("concentracion"))
                .andExpect(model().attributeExists("tarea", "duracionMinutos"))
                .andExpect(content().string(allOf(
                        containsString("Iniciar concentración"),
                        containsString("1 h 30 min"),
                        containsString("Pausar"),
                        containsString("Reanudar"),
                        containsString("Finalizar"),
                        containsString("Tiempo terminado"),
                        containsString("/js/concentracion.js")
                )));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(containsString("Iniciar concentración")));

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(containsString("Iniciar concentración")));
    }

    @Test
    public void concentracionSinDuracionUsa25MinutosPorDefecto() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("duracionMinutos", 25))
                .andExpect(content().string(allOf(
                        containsString("25 min"),
                        containsString("según tu configuración")
                )));
    }

    @Test
    public void iniciarConcentracionPoneTareaEnProgreso() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/concentracion/iniciar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId + "/concentracion?nueva=1"));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.IN_PROGRESS);
    }

    @Test
    public void finalizarConcentracionMarcaTareaTerminada() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.IN_PROGRESS);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .param("inicio", "2026-12-09T10:00")
                        .param("fin", "2026-12-09T10:05")
                        .param("tipo", "TIEMPO_ESTIMADO")
                        .param("duracionMinutos", "5")
                        .param("finalizar", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.DONE);
    }

    @Test
    public void botonesDeConcentracionDependenDelEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 9, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(containsString("Iniciar concentración")));
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(containsString("Iniciar concentración")));

        tareaService.cambiaEstadoTarea(tareaId, Estado.IN_PROGRESS);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(allOf(
                        containsString("Continuar concentración"),
                        not(containsString("Iniciar concentración"))
                )));
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(allOf(
                        containsString("Continuar concentración"),
                        not(containsString("Iniciar concentración"))
                )));

        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(content().string(allOf(
                        not(containsString("Iniciar concentración")),
                        not(containsString("Continuar concentración"))
                )));
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(allOf(
                        not(containsString("Iniciar concentración")),
                        not(containsString("Continuar concentración"))
                )));

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void detalleTareaMuestraListaSoloLecturaDeSesiones() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 11, 30), TipoSesion.POMODORO);
        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 12, 0), fechaHora(2026, 12, 9, 12, 30), TipoSesion.TIEMPO_ESTIMADO);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Sesiones de trabajo"),
                        containsString("Pomodoro"),
                        containsString("Tiempo estimado"),
                        containsString("1 h 30 min"),
                        not(containsString("Editar sesión")),
                        not(containsString("Borrar sesión"))
                )));
    }

    @Test
    public void concentracionTieneIndicadorGlobalYProteccionDeFinalizacion() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("concentracionNavbar"),
                        containsString("/js/concentracion.js")
                )));

        this.mockMvc.perform(get("/js/concentracion.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("guardando"),
                        containsString("finalizando"),
                        containsString("guardarAlSalir"),
                        containsString("nueva"),
                        containsString("localStorage")
                )));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("concentracionNavbar")));
    }

    @Test
    public void finalizarConcentracionEnElMismoMinutoMarcaTareaTerminada() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.IN_PROGRESS);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .param("inicio", "2026-12-09T10:00")
                        .param("fin", "2026-12-09T10:00")
                        .param("tipo", "TIEMPO_ESTIMADO")
                        .param("duracionMinutos", "1")
                        .param("finalizar", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.DONE);
        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(1);
    }

    @Test
    public void concentracionUsaMinutosDeTrabajoDeLaConfiguracion() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        configuracionPomodoroService.guardarConfiguracion(usuarioId, 40, 8, 20, 3);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("duracionMinutos", 40))
                .andExpect(content().string(allOf(
                        containsString("40 min"),
                        containsString("8 min"),
                        containsString("20 min"),
                        containsString("3 pomodoros")
                )));
    }

    @Test
    public void concentracionPermiteElegirModoPomodoroYVerCiclo() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        configuracionPomodoroService.guardarConfiguracion(usuarioId, 25, 5, 15, 4);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/concentracion"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tiempo estimado"),
                        containsString("Pomodoro"),
                        containsString("pomodoros completados"),
                        containsString("Ciclo")
                )));
    }

    @Test
    public void finalizarConcentracionDesdeDescansoMarcaTareaTerminada() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.IN_PROGRESS);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/concentracion/finalizar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.DONE);
    }

    @Test
    public void sesionQueSuperaLaEstimacionProponeReajustar() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 30, true);
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 10, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        MockHttpSession session = new MockHttpSession();

        this.mockMvc.perform(post("/tareas/" + tareaId + "/sesiones")
                        .session(session)
                        .param("inicio", "2026-12-10T10:00")
                        .param("fin", "2026-12-10T10:40")
                        .param("tipo", "POMODORO")
                        .param("duracionMinutos", "40")
                        .param("finalizar", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tareaId));

        this.mockMvc.perform(get("/tareas/" + tareaId).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Has dedicado 10 minutos más"),
                        containsString("Reajustar el día")
                )));
    }
}
