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
import org.springframework.transaction.annotation.Transactional;

import madstodolist.dto.HistorialData;
import madstodolist.dto.ProyectoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Proyecto;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
import madstodolist.repository.ProyectoRepository;
import madstodolist.repository.TareaRepository;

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

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    HistorialService historialService;

    private UsuarioData crearUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    private TareaData crearTareaBD() {
        UsuarioData usuario = crearUsuarioBD("user@ua");
        return tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea de prueba");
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

    @Test
    @Transactional
    public void moverTareaDeProyecto1AProyecto2() {
        // Given: un usuario con dos tareas y un proyecto para cada tarea
        UsuarioData usuario = crearUsuarioBD("user@ua");
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 1");
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 2");

        List<TareaData> tareasProyecto1 = new ArrayList<TareaData>();
        tareasProyecto1.add(tarea1);
        proyectoService.crearProyecto(tareasProyecto1);
        Long proyecto1Id = tareaRepository.findById(tarea1.getId()).orElse(null).getProyecto().getId();

        List<TareaData> tareasProyecto2 = new ArrayList<TareaData>();
        tareasProyecto2.add(tarea2);
        proyectoService.crearProyecto(tareasProyecto2);
        Long proyecto2Id = tareaRepository.findById(tarea2.getId()).orElse(null).getProyecto().getId();

        // When: movemos la tarea del proyecto 1 al proyecto 2
        proyectoService.moverTarea(tarea1.getId(), proyecto2Id);

        // Then: la tarea ya no está en el proyecto 1 y sí está en el proyecto 2
        Proyecto proyecto1 = proyectoRepository.findById(proyecto1Id).orElse(null);
        Proyecto proyecto2 = proyectoRepository.findById(proyecto2Id).orElse(null);

        assertThat(proyecto1.getTareas()).extracting(Tarea::getId).doesNotContain(tarea1.getId());
        assertThat(proyecto2.getTareas()).extracting(Tarea::getId).contains(tarea1.getId());
    }

    @Test
    @Transactional
    public void moverTareaAProyectoNuloEliminaElProyectoSiQuedaVacio() {
        // Given: un proyecto con una única tarea
        UsuarioData usuario = crearUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 1");
        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto temporal");
        proyectoService.moverTarea(tarea.getId(), proyecto.getId());

        // When: movemos la tarea a ningún proyecto
        proyectoService.moverTarea(tarea.getId(), null);

        // Then: la tarea se queda sin proyecto y el proyecto vacío se elimina
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getProyecto()).isNull();
        assertThat(proyectoRepository.findById(proyecto.getId())).isEmpty();
    }

    @Test
    @Transactional
    public void moverTareaAProyectoNuloMantieneElProyectoSiTieneMasTareas() {
        // Given: un proyecto con dos tareas
        UsuarioData usuario = crearUsuarioBD("user@ua");
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 1");
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 2");
        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto compartido");
        proyectoService.moverTarea(tarea1.getId(), proyecto.getId());
        proyectoService.moverTarea(tarea2.getId(), proyecto.getId());

        // When: sacamos una de las tareas del proyecto
        proyectoService.moverTarea(tarea1.getId(), null);

        // Then: el proyecto se mantiene porque todavía tiene la otra tarea
        Proyecto proyectoBD = proyectoRepository.findById(proyecto.getId()).orElse(null);
        assertThat(proyectoBD).isNotNull();
        assertThat(proyectoBD.getTareas()).extracting(Tarea::getId).containsExactly(tarea2.getId());
    }

    @Test
    @Transactional
    public void moverTareaAProyectoNuloSacaLaTareaDelProyecto() {
        // Given: una tarea que forma parte de un proyecto
        UsuarioData usuario = crearUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 1");

        List<TareaData> tareas = new ArrayList<TareaData>();
        tareas.add(tarea);
        proyectoService.crearProyecto(tareas);
        Long proyectoId = tareaRepository.findById(tarea.getId()).orElse(null).getProyecto().getId();

        // When: movemos la tarea a ningún proyecto
        proyectoService.moverTarea(tarea.getId(), null);

        // Then: la tarea se queda sin proyecto y el proyecto vacío se elimina
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        assertThat(tareaBD.getProyecto()).isNull();
        assertThat(proyectoRepository.findById(proyectoId)).isEmpty();
    }

    @Test
    @Transactional
    public void moverTareaAProyectoRegistraHistorial() {
        UsuarioData usuario = crearUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea 1");
        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto");

        proyectoService.moverTarea(tarea.getId(), proyecto.getId());

        assertThat(historialService.historialTarea(tarea.getId()))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.PROYECTO);
    }
}
