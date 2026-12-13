package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class CategoriaServiceTest {

    @Autowired
    private CategoriaService categoriaService;
    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private TareaService tareaService;

    private UsuarioData registrar(String email) {
        UsuarioData u = new UsuarioData();
        u.setEmail(email);
        u.setPassword("p");
        return usuarioService.registrar(u);
    }

    @Test
    public void crearListarEditarYEliminarCategoria() {
        UsuarioData usuario = registrar("user@ua");
        CategoriaData creada = categoriaService.crear(usuario.getId(), "Trabajo", "#64B5F6");

        assertThat(creada.getId()).isNotNull();
        assertThat(creada.getNombre()).isEqualTo("Trabajo");
        assertThat(creada.getColor()).isEqualTo("#64B5F6");

        List<CategoriaData> listado = categoriaService.listarPorUsuario(usuario.getId());
        assertThat(listado).hasSize(1);

        CategoriaData editada = categoriaService.editar(creada.getId(), usuario.getId(), "Personal", "#81C784");
        assertThat(editada.getNombre()).isEqualTo("Personal");
        assertThat(editada.getColor()).isEqualTo("#81C784");

        categoriaService.eliminar(creada.getId(), usuario.getId());
        assertThat(categoriaService.listarPorUsuario(usuario.getId())).isEmpty();
    }

    @Test
    public void noPermiteCategoriaDuplicadaPorNombreParaMismoUsuario() {
        UsuarioData usuario = registrar("dup@ua");
        categoriaService.crear(usuario.getId(), "Trabajo", "#64B5F6");

        final Long uid = usuario.getId();
        assertThatThrownBy(() -> categoriaService.crear(uid, "trabajo", "#E57373"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void usuarioNoPuedeUsarCategoriaDeOtroUsuario() {
        UsuarioData u1 = registrar("u1@ua");
        UsuarioData u2 = registrar("u2@ua");
        CategoriaData catU1 = categoriaService.crear(u1.getId(), "U1", "#64B5F6");

        final Long catId = catU1.getId();
        final Long u2Id = u2.getId();
        assertThat(categoriaService.findByIdAndUsuario(catId, u2Id)).isNull();
        assertThatThrownBy(() -> categoriaService.editar(catId, u2Id, "Hack", "#E57373"))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> categoriaService.eliminar(catId, u2Id))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void noPermiteAsignarCategoriaAjenaAlCrearOEditarTarea() {
        UsuarioData u1 = registrar("a1@ua");
        UsuarioData u2 = registrar("a2@ua");
        CategoriaData catU2 = categoriaService.crear(u2.getId(), "Ajena", "#BA68C8");

        final Long u1Id = u1.getId();
        final Long catU2Id = catU2.getId();
        assertThatThrownBy(() -> tareaService.nuevaTareaUsuario(u1Id, "Tarea", null, null, null, catU2Id))
                .isInstanceOf(TareaServiceException.class);

        TareaData tarea = tareaService.nuevaTareaUsuario(u1.getId(), "Tarea propia", null, null, null, null);
        final Long tareaId = tarea.getId();
        assertThatThrownBy(() -> tareaService.modificaTarea(tareaId, "Tarea propia",
                tarea.getPrioridad(), tarea.getEstado(), tarea.getColor(),
                tarea.getFechaLimite(), true, tarea.getDuracionMinutos(), true,
                catU2Id, true))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void eliminarCategoriaDejaTareasSinCategoria() {
        UsuarioData usuario = registrar("del@ua");
        CategoriaData cat = categoriaService.crear(usuario.getId(), "Temporal", "#FFB74D");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Con categoria", null, null, null, cat.getId());

        assertThat(tareaService.findById(tarea.getId()).getCategoriaId()).isEqualTo(cat.getId());

        categoriaService.eliminar(cat.getId(), usuario.getId());

        TareaData trasBorrar = tareaService.findById(tarea.getId());
        assertThat(trasBorrar).isNotNull();
        assertThat(trasBorrar.getCategoriaId()).isNull();
        assertThat(trasBorrar.getCategoriaNombre()).isNull();
    }

    @Test
    public void filtrarTareasPorCategoriaYSinCategoria() {
        UsuarioData usuario = registrar("filtro@ua");
        CategoriaData c1 = categoriaService.crear(usuario.getId(), "Trabajo", "#64B5F6");
        CategoriaData c2 = categoriaService.crear(usuario.getId(), "Casa", "#81C784");
        tareaService.nuevaTareaUsuario(usuario.getId(), "T1", null, null, null, c1.getId());
        tareaService.nuevaTareaUsuario(usuario.getId(), "T2", null, null, null, c2.getId());
        tareaService.nuevaTareaUsuario(usuario.getId(), "T3", null, null, null, null);

        List<TareaData> soloTrabajo = tareaService.allTareasUsuarioFiltradas(usuario.getId(), null, null, null, c1.getId());
        assertThat(soloTrabajo).extracting("titulo").containsExactly("T1");

        List<TareaData> sinCategoria = tareaService.allTareasUsuarioFiltradas(usuario.getId(), null, null, null, -1L);
        assertThat(sinCategoria).extracting("titulo").containsExactly("T3");
    }
}
