package madstodolist.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.repository.ProyectoRepository;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ProyectoServiceTest {
    @Autowired
    ProyectoService proyectoService;

    @Autowired
    TareaService tareaService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ProyectoRepository proyectoRepository;

    private TareaData crearTareaBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);
        return tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Tarea de prueba");
    }

    @Test 
    public void crearProyectoSinTareasLanzaError(){
        // Given: una lista vacía de tareas
        List<TareaData> tareas = new ArrayList<TareaData>();
        // When: se crea un proyecto con una lista vacía
        // Assert: se lanza una excepción de tipo ProyectoVacioException
        assertThrows(ProyectoVacioException.class, () -> proyectoService.crearProyecto(tareas));       
    }

    @Test 
    public void crearProyectoConTareasNoLanzaError(){
        // Given: una tarea en la BD
        TareaData tarea = crearTareaBD();

        List<TareaData> tareas = new ArrayList<TareaData>();
        tareas.add(tarea);
        // When: se crea un proyecto con una lista con tareas
        // Assert: no se lanza ninguna excepción y el proyecto se guarda
        assertDoesNotThrow(() -> proyectoService.crearProyecto(tareas));
        assertThat(proyectoRepository.count()).isEqualTo(1);
    }

    @Test
    public void unaTareaSoloPuedePertenecerAUnProyecto(){
        // Given: una tarea que ya forma parte de un proyecto
        TareaData tarea = crearTareaBD();
        List<TareaData> tareas = new ArrayList<TareaData>();
        tareas.add(tarea);
        proyectoService.crearProyecto(tareas);

        // When: se intenta crear otro proyecto con la misma tarea
        // Assert: se lanza una excepción y no se guarda el segundo proyecto
        assertThrows(ProyectoServiceException.class, () -> proyectoService.crearProyecto(tareas));
        assertThat(proyectoRepository.count()).isEqualTo(1);
    }
}
