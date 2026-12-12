package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class EquipoTareasWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Map<String, Long> crearEquipoConMiembros() {
        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setPassword("123");
        admin.setNombre("Admin");
        admin = usuarioService.registrar(admin);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro.setNombre("Miembro");
        miembro = usuarioService.registrar(miembro);

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        otro.setNombre("Otro");
        otro = usuarioService.registrar(otro);

        EquipoData equipo = equipoService.crearEquipo("Equipo Web", admin.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        Map<String, Long> ids = new HashMap<>();
        ids.put("equipoId", equipo.getId());
        ids.put("adminId", admin.getId());
        ids.put("miembroId", miembro.getId());
        ids.put("otroId", otro.getId());
        return ids;
    }

    @Test
    public void detalleEquipoMuestraTareasDelEquipo() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea visible");

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(view().name("descripcionEquipo"))
                .andExpect(content().string(containsString("Tareas del equipo")))
                .andExpect(content().string(containsString("Tarea visible")))
                .andExpect(content().string(containsString("Admin")))
                .andExpect(content().string(containsString("Por hacer")))
                .andExpect(content().string(containsString("Sin prioridad")))
                .andExpect(content().string(containsString(
                        "/tareas/" + tarea.getId() + "/asignar")));
    }

    @Test
    public void detalleEquipoNoMuestraTareasAUnNoMiembro() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();
        tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea privada del equipo");

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("otroId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(view().name("descripcionEquipo"))
                .andExpect(content().string(not(containsString("Tareas del equipo"))))
                .andExpect(content().string(not(containsString("Tarea privada del equipo"))));
    }

    @Test
    public void miembroPuedeAccederAlFormularioDeNuevaTareaDeEquipo() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId") + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevaTareaEquipo"))
                .andExpect(content().string(containsString("Nueva tarea para el equipo")));
    }

    @Test
    public void noMiembroNoPuedeAccederAlFormularioDeNuevaTarea() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("otroId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId") + "/tareas/nueva"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void crearTareaDesdeElDetalleDelEquipo() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/tareas")
                        .param("titulo", "Nueva tarea de equipo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("mensaje", "Tarea del equipo creada correctamente"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nueva tarea de equipo")));

        TareaData tarea = tareaService.tareasEquipo(
                ids.get("equipoId"), ids.get("adminId")).get(0);
        assertThat(tarea.getUsuarioId()).isEqualTo(ids.get("miembroId"));
    }

    @Test
    public void asignarTareaDeEquipoDesdeElDetalle() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea asignable");

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("adminId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId")
                        + "/tareas/" + tarea.getId() + "/asignar")
                        .param("destinoId", String.valueOf(ids.get("miembroId"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("mensaje", "Tarea asignada correctamente"));

        TareaData tareaBD = tareaService.findById(tarea.getId());
        assertThat(tareaBD.getUsuarioId()).isEqualTo(ids.get("miembroId"));
        assertThat(tareaBD.getEquipoId()).isEqualTo(ids.get("equipoId"));
    }

    @Test
    public void noMiembroNoPuedeAsignarTareaDeEquipo() throws Exception {
        Map<String, Long> ids = crearEquipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea asignable");

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("otroId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId")
                        + "/tareas/" + tarea.getId() + "/asignar")
                        .param("destinoId", String.valueOf(ids.get("miembroId"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("error", containsString("miembros")));

        assertThat(tareaService.findById(tarea.getId()).getUsuarioId())
                .isEqualTo(ids.get("adminId"));
    }
}
