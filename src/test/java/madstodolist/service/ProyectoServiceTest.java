package madstodolist.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import madstodolist.dto.TareaData;

public class ProyectoServiceTest {
    @Autowired
    ProyectoService proyectoService;

    @Test 
    public void crearProyectoSinTareasLanzaError(){
        // Given: una lista vacía de tareas
        List<TareaData> tareas = new ArrayList<TareaData>();
        // When: se crea un proyecto con una lista vacía
        // Assert: se lanza una excepción de tipo ProyectoVacioException
        assertThrows(ProyectoVacioException.class, () -> proyectoService.crearProyecto(tareas));
        
    }
}
