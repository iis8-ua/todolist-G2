package madstodolist.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import madstodolist.dto.TareaData;

@SpringBootTest
public class ProyectoServiceTest {
    @Autowired
    ProyectoService proyectoService;

    @Autowired 
    TareaService tareaService;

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
        // Given: una lista con una tarea
        List<TareaData> tareas = new ArrayList<TareaData>();
        TareaData tarea = new TareaData();
        tarea.setTitulo("Tarea de prueba");
        tareas.add(tarea);
        // When: se crea un proyecto con una lista con tareas
        // Assert: no se lanza ninguna excepción
        assertDoesNotThrow(() -> proyectoService.crearProyecto(tareas));
    }
}
