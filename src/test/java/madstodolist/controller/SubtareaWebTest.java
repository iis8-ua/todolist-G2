package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.SubtareaService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
public class SubtareaWebTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private TareaService tareaService;
    @Autowired
    private SubtareaService subtareaService;
    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData registrar(String email) {
        UsuarioData u = new UsuarioData();
        u.setEmail(email);
        u.setPassword("p");
        return usuarioService.registrar(u);
    }

    @Test
    public void gestionSubtareasCrearEditarCompletarEliminar() throws Exception {
        UsuarioData usuario = registrar("web.sub@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea padre", null, null, null, null);

        // Crear subtarea
        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/subtareas")
                        .param("titulo", "Subtarea 1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tarea.getId()));

        assertThat(subtareaService.listarSubtareasTarea(tarea.getId())).hasSize(1);

        SubtareaData sub = subtareaService.listarSubtareasTarea(tarea.getId()).get(0);

        // Editar subtarea
        this.mockMvc.perform(post("/subtareas/" + sub.getId() + "/editar")
                        .param("titulo", "Subtarea editada"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tareas/" + tarea.getId()));

        assertThat(subtareaService.findById(sub.getId()).getTitulo()).isEqualTo("Subtarea editada");

        // Completar subtarea
        this.mockMvc.perform(post("/subtareas/" + sub.getId() + "/completar")
                        .param("completada", "true"))
                .andExpect(status().is3xxRedirection());

        assertThat(subtareaService.findById(sub.getId()).isCompletada()).isTrue();

        // Eliminar subtarea
        this.mockMvc.perform(post("/subtareas/" + sub.getId() + "/eliminar"))
                .andExpect(status().is3xxRedirection());

        assertThat(subtareaService.findById(sub.getId())).isNull();
        assertThat(subtareaService.listarSubtareasTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void detalleMuestraProgresoSubtareas() throws Exception {
        UsuarioData usuario = registrar("progreso.web@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea progreso", null, null, null, null);
        subtareaService.crear(tarea.getId(), usuario.getId(), "S1");
        subtareaService.crear(tarea.getId(), usuario.getId(), "S2");

        this.mockMvc.perform(get("/tareas/" + tarea.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("S1")))
                .andExpect(content().string(containsString("S2")))
                .andExpect(content().string(containsString("0 de 2 subtareas completadas")));
    }

    @Test
    public void crearSubtareaSinTituloMuestraError() throws Exception {
        UsuarioData usuario = registrar("notitulo.web@ua");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea", null, null, null, null);

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/subtareas")
                        .param("titulo", ""))
                .andExpect(status().is3xxRedirection());

        assertThat(subtareaService.listarSubtareasTarea(tarea.getId())).isEmpty();
    }
}
