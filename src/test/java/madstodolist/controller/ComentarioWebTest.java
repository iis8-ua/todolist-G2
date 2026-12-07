package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.ComentarioData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.repository.ComentarioRepository;
import madstodolist.service.ComentarioService;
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
public class ComentarioWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private ComentarioRepository comentarioRepository;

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

    Long addOtroUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("otro@ua");
        usuario.setPassword("123");
        usuario.setNombre("Otro Usuario");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void detalleTareaMuestraComentariosYFormulario() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(status().isOk())
                .andExpect(view().name("detalleTarea"))
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Añadir comentario"),
                        containsString("name=\"texto\""))));
    }

    @Test
    public void detalleTareaMuestraAutorYFecha() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Comentario de prueba");
        String fecha = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(comentario.getFechaCreacion());
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(allOf(
                        containsString("Comentario de prueba"),
                        containsString("Usuario Ejemplo"),
                        containsString(fecha))));
    }

    @Test
    public void detalleTareaDeOtroUsuarioDevuelveNoAutorizado() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long otroUsuarioId = addOtroUsuario();
        when(managerUserSession.usuarioLogeado()).thenReturn(otroUsuarioId);

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void añadirComentarioRedirigeYAparece() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/comentarios")
                        .param("texto", "Nuevo comentario"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + ids.get("tareaId")))
                .andExpect(flash().attribute("mensaje", "Comentario añadido correctamente"));

        assertThat(comentarioService.comentariosTarea(ids.get("tareaId"))).hasSize(1);

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(containsString("Nuevo comentario")));
    }

    @Test
    public void añadirComentarioVacioMuestraErrorYNoGuarda() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/tareas/" + ids.get("tareaId") + "/comentarios")
                        .param("texto", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "El comentario no puede estar vacío"));

        assertThat(comentarioService.comentariosTarea(ids.get("tareaId"))).isEmpty();
    }

    @Test
    public void editarComentarioPropio() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Original");
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Actualizado"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + ids.get("tareaId")));

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Actualizado");

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(containsString("Actualizado")));
    }

    @Test
    public void borrarComentarioPropio() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Para borrar");
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + ids.get("tareaId")));

        assertThat(comentarioService.findById(comentario.getId())).isNull();

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId")))
                .andExpect(content().string(not(containsString("Para borrar"))));
    }

    @Test
    public void editarComentarioDeOtroUsuarioDevuelve403() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long otroUsuarioId = addOtroUsuario();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), otroUsuarioId, "Comentario ajeno");
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/comentarios/" + comentario.getId() + "/editar")
                        .param("texto", "Intento"))
                .andExpect(status().isForbidden());

        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Comentario ajeno");
    }

    @Test
    public void borrarComentarioDeOtroUsuarioDevuelve403() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long otroUsuarioId = addOtroUsuario();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), otroUsuarioId, "Comentario ajeno");
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(post("/comentarios/" + comentario.getId() + "/borrar"))
                .andExpect(status().isForbidden());

        assertThat(comentarioService.findById(comentario.getId())).isNotNull();
    }

    @Test
    public void listaTareasMuestraAccionVer() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Ver"),
                        containsString("href=\"/tareas/" + ids.get("tareaId") + "\""))));
    }

    @Test
    public void borrarTareaBorraSusComentarios() throws Exception {
        Map<String, Long> ids = addUsuarioTareaBD();
        comentarioService.nuevoComentario(ids.get("tareaId"), ids.get("usuarioId"), "Comentario");
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(delete("/tareas/" + ids.get("tareaId")))
                .andExpect(status().isOk());

        assertThat(comentarioRepository.count()).isZero();
    }
}
