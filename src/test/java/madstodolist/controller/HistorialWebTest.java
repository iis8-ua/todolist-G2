package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.repository.HistorialRepository;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class HistorialWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private HistorialRepository historialRepository;

    @MockBean
    private ManagerUserSession managerUserSession;

    Map<String, Long> addUsuarioTareaBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario.setNombre("Usuario Ejemplo");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuario.getId());
        ids.put("tareaId", tarea.getId());
        return ids;
    }

    @Test
    public void detalleMuestraSeccionHistorial() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(status().isOk())
                .andExpect(view().name("detalleTarea"))
                .andExpect(content().string(allOf(
                        containsString("Historial"),
                        containsString("Tarea creada"))));
    }

    @Test
    public void detalleMuestraFechaCreacionYUltimaModificacion() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        TareaData tarea = tareaService.findById(ids.get("tareaId"));
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        String creacion = formato.format(tarea.getFechaCreacion());
        String modificacion = formato.format(tarea.getFechaUltimaModificacion());
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(allOf(
                        containsString("Creada"),
                        containsString(creacion),
                        containsString("Última modificación"),
                        containsString(modificacion))));
    }

    @Test
    public void detalleMuestraEntradaDeCambioDeTitulo() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        tareaService.modificaTarea(ids.get("tareaId"), "Limpiar coche", null, null, null);
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(allOf(
                        containsString("Título"),
                        containsString("Lavar coche"),
                        containsString("Limpiar coche"))));
    }

    @Test
    public void historialNoTieneAccionesDeEdicionNiBorrado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(allOf(
                        not(containsString("Editar historial")),
                        not(containsString("Borrar historial")),
                        not(containsString("/historial/")))));
    }

    @Test
    public void historialSeMantieneAlRecargar() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(containsString("Tarea creada")));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(containsString("Tarea creada")));
    }

    @Test
    public void borrarTareaBorraSuHistorial() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(delete("/tareas/" + ids.get("tareaId")))
                .andExpect(status().isOk());

        assertThat(historialRepository.count()).isZero();
    }
}
