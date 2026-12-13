package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.CategoriaService;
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
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
public class CategoriaWebTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private CategoriaService categoriaService;
    @Autowired
    private TareaService tareaService;
    @MockBean
    private ManagerUserSession managerUserSession;

    @Test
    public void gestionCategoriasListaYCrear() throws Exception {
        UsuarioData usuario = new UsuarioData(); usuario.setEmail("ana.garcia@ua"); usuario.setPassword("p"); usuario = usuarioService.registrar(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/categorias")
                        .param("nombre", "Trabajo")
                        .param("color", "#64B5F6"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId() + "/categorias"));

        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Trabajo"), containsString("#64B5F6"))));
    }

    @Test
    public void editarCategoria() throws Exception {
        UsuarioData usuario = new UsuarioData(); usuario.setEmail("edit@ua"); usuario.setPassword("p"); usuario = usuarioService.registrar(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        CategoriaData cat = categoriaService.crear(usuario.getId(), "Antes", "#E57373");

        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/categorias/" + cat.getId() + "/editar")
                        .param("nombre", "Después")
                        .param("color", "#81C784"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId() + "/categorias"));

        CategoriaData actual = categoriaService.findById(cat.getId());
        assertThat(actual.getNombre()).isEqualTo("Después");
        assertThat(actual.getColor()).isEqualTo("#81C784");
    }

    @Test
    public void eliminarCategoriaDejaTareasSinCategoria() throws Exception {
        UsuarioData usuario = new UsuarioData(); usuario.setEmail("borrar@ua"); usuario.setPassword("p"); usuario = usuarioService.registrar(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        CategoriaData cat = categoriaService.crear(usuario.getId(), "Tmp", "#FFB74D");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea", null, null, null, cat.getId());

        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/categorias/" + cat.getId() + "/eliminar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId() + "/categorias"));

        assertThat(categoriaService.findById(cat.getId())).isNull();
        assertThat(tareaService.findById(tarea.getId()).getCategoriaId()).isNull();
    }

    @Test
    public void noPuedeVerCategoriasDeOtroUsuario() throws Exception {
        UsuarioData u1 = new UsuarioData(); u1.setEmail("u1@ua"); u1.setPassword("p"); u1 = usuarioService.registrar(u1);
        UsuarioData u2 = new UsuarioData(); u2.setEmail("u2@ua"); u2.setPassword("p"); u2 = usuarioService.registrar(u2);
        when(managerUserSession.usuarioLogeado()).thenReturn(u1.getId());

        this.mockMvc.perform(get("/usuarios/" + u2.getId() + "/categorias"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void crearTareaConCategoriaYMostrarlaEnListado() throws Exception {
        UsuarioData usuario = new UsuarioData(); usuario.setEmail("listar@ua"); usuario.setPassword("p"); usuario = usuarioService.registrar(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        CategoriaData cat = categoriaService.crear(usuario.getId(), "Trabajo", "#64B5F6");

        this.mockMvc.perform(post("/usuarios/" + usuario.getId() + "/tareas/nueva")
                        .param("titulo", "Tarea con categoría")
                        .param("categoriaId", cat.getId().toString()))
                .andExpect(status().is3xxRedirection());

        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tarea con categoría")))
                .andExpect(content().string(containsString("Trabajo")))
                .andExpect(content().string(containsString("#64B5F6")));
    }

    @Test
    public void filtrarListadoPorCategoriaYSinCategoria() throws Exception {
        UsuarioData usuario = new UsuarioData(); usuario.setEmail("filtro@ua"); usuario.setPassword("p"); usuario = usuarioService.registrar(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());
        CategoriaData cat = categoriaService.crear(usuario.getId(), "Casa", "#81C784");
        tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea casa", null, null, null, cat.getId());
        tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea suelta", null, null, null, null);

        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas").param("categoriaId", cat.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tarea casa")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Tarea suelta"))));

        this.mockMvc.perform(get("/usuarios/" + usuario.getId() + "/tareas").param("categoriaId", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tarea suelta")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Tarea casa"))));
    }
}
