package madstodolist.service;

import madstodolist.dto.ProgresoSubtareas;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import madstodolist.repository.SubtareaRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class SubtareaServiceTest {

    @Autowired
    private SubtareaService subtareaService;
    @Autowired
    private SubtareaRepository subtareaRepository;
    @Autowired
    private TareaService tareaService;
    @Autowired
    private UsuarioService usuarioService;

    private UsuarioData registrar(String email) {
        UsuarioData u = new UsuarioData();
        u.setEmail(email);
        u.setPassword("p");
        return usuarioService.registrar(u);
    }

    @Test
    public void crearListarEditarCompletarYEliminarSubtarea() {
        UsuarioData usuario = registrar("sub@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea padre", null, null, null, null);

        SubtareaData sub1 = subtareaService.crear(tarea.getId(), usuario.getId(), "Paso 1");
        SubtareaData sub2 = subtareaService.crear(tarea.getId(), usuario.getId(), "Paso 2");

        assertThat(sub1.getId()).isNotNull();
        assertThat(sub1.getTitulo()).isEqualTo("Paso 1");
        assertThat(sub1.isCompletada()).isFalse();
        assertThat(sub2.isCompletada()).isFalse();

        List<SubtareaData> listado = subtareaService.listarSubtareasTarea(tarea.getId());
        assertThat(listado).hasSize(2);

        SubtareaData editada = subtareaService.editar(sub1.getId(), usuario.getId(), "Paso 1 actualizado");
        assertThat(editada.getTitulo()).isEqualTo("Paso 1 actualizado");

        SubtareaData completada = subtareaService.completar(sub1.getId(), usuario.getId(), true);
        assertThat(completada.isCompletada()).isTrue();

        subtareaService.eliminar(sub2.getId(), usuario.getId());
        assertThat(subtareaService.listarSubtareasTarea(tarea.getId())).hasSize(1);
        assertThat(subtareaService.findById(sub2.getId())).isNull();
    }

    @Test
    public void calcularProgresoSubtareas() {
        UsuarioData usuario = registrar("progreso@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea progreso", null, null, null, null);

        subtareaService.crear(tarea.getId(), usuario.getId(), "S1");
        subtareaService.crear(tarea.getId(), usuario.getId(), "S2");
        subtareaService.crear(tarea.getId(), usuario.getId(), "S3");

        ProgresoSubtareas progreso = subtareaService.calcularProgreso(tarea.getId());
        assertThat(progreso.getTotal()).isEqualTo(3);
        assertThat(progreso.getCompletadas()).isEqualTo(0);
        assertThat(progreso.getPorcentaje()).isEqualTo(0);

        subtareaService.completar(subtareaService.listarSubtareasTarea(tarea.getId()).get(0).getId(), usuario.getId(), true);

        progreso = subtareaService.calcularProgreso(tarea.getId());
        assertThat(progreso.getCompletadas()).isEqualTo(1);
        assertThat(progreso.getPorcentaje()).isEqualTo(33);
    }

    @Test
    public void usuarioNoPuedeGestionarSubtareasDeOtroUsuario() {
        UsuarioData u1 = registrar("u1@ua");
        UsuarioData u2 = registrar("u2@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(u1.getId(), "Tarea u1", null, null, null, null);

        SubtareaData sub = subtareaService.crear(tarea.getId(), u1.getId(), "S1");

        final Long subId = sub.getId();
        final Long u2Id = u2.getId();
        assertThatThrownBy(() -> subtareaService.editar(subId, u2Id, "Hack"))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> subtareaService.completar(subId, u2Id, true))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> subtareaService.eliminar(subId, u2Id))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void noPermiteSubtareaSinTitulo() {
        UsuarioData usuario = registrar("notitulo@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea", null, null, null, null);

        assertThatThrownBy(() -> subtareaService.crear(tarea.getId(), usuario.getId(), ""))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> subtareaService.crear(tarea.getId(), usuario.getId(), null))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void eliminarTareaEliminaSusSubtareas() {
        UsuarioData usuario = registrar("borrar@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea a borrar", null, null, null, null);
        subtareaService.crear(tarea.getId(), usuario.getId(), "S1");

        assertThat(subtareaService.listarSubtareasTarea(tarea.getId())).hasSize(1);

        tareaService.borraTarea(tarea.getId());
        assertThat(subtareaRepository.count()).isZero();
    }
}
