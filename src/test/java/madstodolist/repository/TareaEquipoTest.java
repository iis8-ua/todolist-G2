package madstodolist.repository;

import madstodolist.model.Equipo;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    EquipoRepository equipoRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    EntityManager entityManager;

    @Test
    @Transactional
    public void tareaDeEquipoSeGuardaConEquipoYSinResponsable() {
        Usuario usuario = usuarioRepository.save(new Usuario("user@ua"));
        Equipo equipo = equipoRepository.save(new Equipo("Equipo A"));

        Tarea tarea = new Tarea(equipo, usuario, "Tarea de equipo");
        tarea.setUsuario(null);
        tareaRepository.save(tarea);
        entityManager.flush();
        entityManager.clear();

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.getEquipo().getId()).isEqualTo(equipo.getId());
        assertThat(tareaBD.getUsuario()).isNull();
    }

    @Test
    @Transactional
    public void buscarTareasPorEquipoDevuelveSoloLasDelEquipo() {
        Usuario usuario = usuarioRepository.save(new Usuario("user@ua"));
        Equipo equipo = equipoRepository.save(new Equipo("Equipo A"));
        Equipo otroEquipo = equipoRepository.save(new Equipo("Equipo B"));

        tareaRepository.save(new Tarea(equipo, usuario, "Equipo A 1"));
        tareaRepository.save(new Tarea(equipo, usuario, "Equipo A 2"));
        tareaRepository.save(new Tarea(otroEquipo, usuario, "Equipo B"));

        List<Tarea> tareas = tareaRepository.findByEquipoIdOrderByFechaCreacionDesc(equipo.getId());

        assertThat(tareas).extracting(Tarea::getTitulo)
                .containsExactlyInAnyOrder("Equipo A 1", "Equipo A 2");
    }
}
