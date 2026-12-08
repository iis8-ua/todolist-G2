package madstodolist.service;

import madstodolist.dto.HistorialData;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
import madstodolist.model.Usuario;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class HistorialServiceTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    HistorialService historialService;

    private Tarea crearTarea(String email) {
        Usuario usuario = new Usuario(email);
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Tarea de prueba");
        return tareaRepository.save(tarea);
    }

    @Test
    @Transactional
    public void registrarEntradaDeHistorial() {
        Tarea tarea = crearTarea("user@ua");

        historialService.registrar(tarea, TipoHistorial.TITULO, "Título: A → B");

        List<HistorialData> historial = historialService.historialTarea(tarea.getId());
        assertThat(historial).hasSize(1);

        HistorialData entrada = historial.get(0);
        assertThat(entrada.getId()).isNotNull();
        assertThat(entrada.getTareaId()).isEqualTo(tarea.getId());
        assertThat(entrada.getTipo()).isEqualTo(TipoHistorial.TITULO);
        assertThat(entrada.getDescripcion()).isEqualTo("Título: A → B");
        assertThat(entrada.getFecha()).isNotNull();
    }

    @Test
    @Transactional
    public void historialTareaSeDevuelveOrdenado() {
        Tarea tarea = crearTarea("user@ua");

        historialService.registrar(tarea, TipoHistorial.CREACION, "Primera");
        historialService.registrar(tarea, TipoHistorial.TITULO, "Segunda");

        List<HistorialData> historial = historialService.historialTarea(tarea.getId());

        assertThat(historial).extracting(HistorialData::getDescripcion)
                .containsExactly("Primera", "Segunda");
    }

    @Test
    @Transactional
    public void historialDeTareaSinEntradasEsVacio() {
        Tarea tarea = crearTarea("user@ua");

        assertThat(historialService.historialTarea(tarea.getId())).isEmpty();
    }
}
