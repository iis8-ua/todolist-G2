package madstodolist.repository;

import madstodolist.model.Historial;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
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
public class HistorialTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    HistorialRepository historialRepository;

    @Autowired
    EntityManager entityManager;

    private Tarea crearTarea(String email, String titulo) {
        Usuario usuario = new Usuario(email);
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, titulo);
        tareaRepository.save(tarea);
        return tarea;
    }

    @Test
    public void crearHistorial() {
        Tarea tarea = crearTarea("user@ua", "Lavar coche");

        Historial historial = new Historial(tarea, TipoHistorial.CREACION, "Tarea creada");

        assertThat(historial.getTipo()).isEqualTo(TipoHistorial.CREACION);
        assertThat(historial.getDescripcion()).isEqualTo("Tarea creada");
        assertThat(historial.getFecha()).isNotNull();
        assertThat(historial.getTarea()).isEqualTo(tarea);
    }

    @Test
    @Transactional
    public void guardarHistorialEnBD() {
        Tarea tarea = crearTarea("user@ua", "Lavar coche");

        Historial historial = new Historial(tarea, TipoHistorial.TITULO, "Título: A → B");
        historialRepository.save(historial);

        assertThat(historial.getId()).isNotNull();

        Historial historialBD = historialRepository.findById(historial.getId()).orElse(null);
        assertThat(historialBD.getTipo()).isEqualTo(TipoHistorial.TITULO);
        assertThat(historialBD.getDescripcion()).isEqualTo("Título: A → B");
        assertThat(historialBD.getTarea()).isEqualTo(tarea);
        assertThat(historialBD.getFecha()).isNotNull();
    }

    @Test
    @Transactional
    public void historialDeUnaTareaSeRecuperaOrdenado() {
        Tarea tarea = crearTarea("user@ua", "Lavar coche");

        historialRepository.save(new Historial(tarea, TipoHistorial.CREACION, "Primera"));
        historialRepository.save(new Historial(tarea, TipoHistorial.TITULO, "Segunda"));

        List<Historial> historial = historialRepository.findByTareaIdOrderByFechaAscIdAsc(tarea.getId());

        assertThat(historial).hasSize(2);
        assertThat(historial.get(0).getDescripcion()).isEqualTo("Primera");
        assertThat(historial.get(1).getDescripcion()).isEqualTo("Segunda");
    }

    @Test
    @Transactional
    public void borrarTareaBorraSuHistorial() {
        Tarea tarea = crearTarea("user@ua", "Lavar coche");

        Historial primero = new Historial(tarea, TipoHistorial.CREACION, "Primera");
        Historial segundo = new Historial(tarea, TipoHistorial.TITULO, "Segunda");
        historialRepository.save(primero);
        historialRepository.save(segundo);

        tareaRepository.delete(tarea);
        entityManager.flush();
        entityManager.clear();

        assertThat(historialRepository.findById(primero.getId())).isEmpty();
        assertThat(historialRepository.findById(segundo.getId())).isEmpty();
        assertThat(historialRepository.count()).isZero();
    }
}
