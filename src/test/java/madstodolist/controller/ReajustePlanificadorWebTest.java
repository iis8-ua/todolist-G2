package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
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
public class ReajustePlanificadorWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Map<String, Long> addUsuarioTareasBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();

        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioId, "T1", null, null, 120);
        tareaService.planificarTarea(tarea1.getId(), fechaHora(diaManana(), 9, 0));

        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "T2", null, null, 60);
        tareaService.planificarTarea(tarea2.getId(), fechaHora(diaManana(), 10, 0));

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioId);
        ids.put("tarea1Id", tarea1.getId());
        ids.put("tarea2Id", tarea2.getId());
        return ids;
    }

    private LocalDate diaManana() {
        return LocalDate.now().plusDays(1);
    }

    private LocalDate diaAyer() {
        return LocalDate.now().minusDays(1);
    }

    private Date fechaHora(LocalDate dia, int hora, int minuto) {
        return Date.from(dia.atTime(hora, minuto)
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    @Test
    public void getReajusteMuestraPropuestaSinCambiarTareas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(model().attributeExists("propuestas"))
                .andExpect(content().string(allOf(
                        containsString("Reajustar el día"),
                        containsString("Hora original"),
                        containsString("Confirmar reajuste"),
                        containsString("T1")
                )));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
    }

    @Test
    public void getReajusteMuestraFormularioEditable() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("datetime-local"),
                        containsString("propuestas[0].nuevaFecha")
                )));
    }

    @Test
    public void postReajusteAplicaLaHoraEditadaPorElUsuario() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        Long tarea2Id = ids.get("tarea2Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString())
                        .param("propuestas[0].mover", "true")
                        .param("propuestas[0].idTarea", tarea1Id.toString())
                        .param("propuestas[0].nuevaFecha", diaManana() + "T15:00")
                        .param("propuestas[1].mover", "true")
                        .param("propuestas[1].idTarea", tarea2Id.toString())
                        .param("propuestas[1].nuevaFecha", diaManana() + "T11:05"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId
                        + "/planificador?fecha=" + diaManana()));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 15, 0));
        assertThat(tareaService.findById(tarea2Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 11, 5));
    }

    @Test
    public void getReajusteDejaDesmarcadasLasFilasNoValidadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reajusteForm",
                        hasProperty("propuestas",
                                everyItem(hasProperty("mover", is(false))))));
    }

    @Test
    public void getReajusteDiaPasadoConTareaImposibleMuestraSinHueco() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea imposible", null, null, 1440);
        tareaService.planificarTarea(tarea.getId(), fechaHora(diaAyer(), 17, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaAyer().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(content().string(containsString("Sin hueco")));
    }

    @Test
    public void postReajusteConFilaDesmarcadaNoMueveEsaTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        Long tarea2Id = ids.get("tarea2Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString())
                        .param("propuestas[0].mover", "false")
                        .param("propuestas[0].idTarea", tarea1Id.toString())
                        .param("propuestas[0].nuevaFecha", diaManana() + "T23:00")
                        .param("propuestas[1].mover", "true")
                        .param("propuestas[1].idTarea", tarea2Id.toString())
                        .param("propuestas[1].nuevaFecha", diaManana() + "T11:05"))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
        assertThat(tareaService.findById(tarea2Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 11, 5));
    }

    @Test
    public void postReajusteConSolapamientoNoAplicaNingunCambio() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        Long tarea2Id = ids.get("tarea2Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString())
                        .param("propuestas[0].mover", "true")
                        .param("propuestas[0].idTarea", tarea1Id.toString())
                        .param("propuestas[0].nuevaFecha", diaManana() + "T15:00")
                        .param("propuestas[1].mover", "true")
                        .param("propuestas[1].idTarea", tarea2Id.toString())
                        .param("propuestas[1].nuevaFecha", diaManana() + "T16:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(content().string(containsString("solapa")))
                .andExpect(model().attribute("reajusteForm",
                        hasProperty("propuestas",
                                hasItem(hasProperty("error", containsString("solapa"))))));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
        assertThat(tareaService.findById(tarea2Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 10, 0));
    }

    @Test
    public void postReajusteFueraDeHorarioNoAplicaNingunCambio() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        Long tarea2Id = ids.get("tarea2Id");
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString())
                        .param("propuestas[0].mover", "true")
                        .param("propuestas[0].idTarea", tarea1Id.toString())
                        .param("propuestas[0].nuevaFecha", diaManana() + "T18:00")
                        .param("propuestas[1].mover", "true")
                        .param("propuestas[1].idTarea", tarea2Id.toString())
                        .param("propuestas[1].nuevaFecha", diaManana() + "T11:05"))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(content().string(containsString("horario")));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
        assertThat(tareaService.findById(tarea2Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 10, 0));
    }

    @Test
    public void postReajusteEnElPasadoNoAplicaNingunCambio() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString())
                        .param("propuestas[0].mover", "true")
                        .param("propuestas[0].idTarea", tarea1Id.toString())
                        .param("propuestas[0].nuevaFecha", diaAyer() + "T10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(content().string(containsString("pasado")));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
    }

    @Test
    public void postReajusteAplicaNuevasHorasYRedirige() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tarea1Id");
        Long tarea2Id = ids.get("tarea2Id");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaManana().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId
                        + "/planificador?fecha=" + diaManana()));

        assertThat(tareaService.findById(tarea1Id).getFechaPlanificada())
                .isEqualTo(fechaHora(diaManana(), 9, 0));
        assertThat(tareaService.findById(tarea2Id).getFechaPlanificada())
                .isNotEqualTo(fechaHora(diaManana(), 10, 0));
    }

    @Test
    public void getReajusteDeUnDiaPasadoProponeReprogramacion() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea atrasada", null, null, 60);
        tareaService.planificarTarea(tarea.getId(), fechaHora(diaAyer(), 17, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador/reajustar")
                        .param("fecha", diaAyer().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("reajustePlanificador"))
                .andExpect(model().attribute("reprogramacion", true))
                .andExpect(content().string(allOf(
                        containsString("Reprogramar pendientes"),
                        not(containsString("No cabe hoy"))
                )));
    }

    @Test
    public void planificadorMuestraBotonReajustarDia() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", diaManana().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reajustar el día")));
    }
}
