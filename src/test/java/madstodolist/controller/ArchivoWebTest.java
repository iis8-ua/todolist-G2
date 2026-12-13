package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Estado;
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
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ArchivoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    Map<String, Long> addUsuarioTareasBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario.setNombre("Usuario Ejemplo");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuario.getId(), "Renovar DNI");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuario.getId());
        ids.put("tareaId", tarea1.getId());
        ids.put("tarea2Id", tarea2.getId());
        return ids;
    }

    Long addOtroUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("otro@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void listadoMuestraCasillaFinalizada() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Finalizada"),
                        containsString("type=\"checkbox\""))));
    }

    @Test
    public void finalizarTareaLaMuestraTachada() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/estado")
                        .param("estado", "DONE"))
                .andExpect(status().is3xxRedirection());

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("tarea-finalizada"))));
    }

    @Test
    public void botonArchivarSoloEnTareasFinalizadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(not(containsString(
                        "action=\"/tareas/" + ids.get("tareaId") + "/archivar\""))));

        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(containsString(
                        "action=\"/tareas/" + ids.get("tareaId") + "/archivar\"")));
    }

    @Test
    public void archivarTareaFinalizadaLaQuitaDeLaLista() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/archivar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + ids.get("usuarioId") + "/tareas"));

        assertThat(tareaService.findById(ids.get("tareaId")).isArchivada()).isTrue();

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(not(containsString("Lavar coche"))));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas"))
                .andExpect(status().isOk())
                .andExpect(view().name("tareasArchivadas"))
                .andExpect(content().string(containsString("Lavar coche")));
    }

    @Test
    public void archivarTareaNoFinalizadaMuestraError() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/archivar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(flash().attribute("error", "Solo se pueden archivar tareas finalizadas"));

        assertThat(tareaService.findById(ids.get("tareaId")).isArchivada()).isFalse();
    }

    @Test
    public void vistaArchivadasSoloMuestraArchivadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        tareaService.archivaTarea(ids.get("tareaId"));
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas"))
                .andExpect(status().isOk())
                .andExpect(view().name("tareasArchivadas"))
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Desarchivar"),
                        not(containsString("Renovar DNI")))));
    }

    @Test
    public void desarchivarDevuelveTareaALaListaPrincipal() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        tareaService.archivaTarea(ids.get("tareaId"));
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/desarchivar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas"));

        assertThat(tareaService.findById(ids.get("tareaId")).isArchivada()).isFalse();

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(containsString("Lavar coche")));
    }

    @Test
    public void menuMuestraEnlaceArchivadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(containsString(
                        "href=\"/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas\"")));
    }

    @Test
    public void archivarTareaDeOtroUsuarioDevuelveNoAutorizado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long otroUsuarioId = addOtroUsuario();
        when(managerUserSession.usuarioLogeado()).thenReturn(otroUsuarioId);

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/archivar"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void archivadaSeMantieneAlRecargar() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        tareaService.archivaTarea(ids.get("tareaId"));
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas"))
                .andExpect(content().string(containsString("Lavar coche")));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas/archivadas"))
                .andExpect(content().string(containsString("Lavar coche")));
    }
}
