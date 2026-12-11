package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.dto.HistorialData;
import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.model.TipoHistorial;
import madstodolist.dto.ProyectoData;
import madstodolist.dto.AnalisisPlanificacion;
import madstodolist.dto.ResumenPlanificador;
import madstodolist.repository.TareaRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Hemos eliminado todos los @Transactional de los tests
// y usado un script para limpiar la BD de test después de
// cada test
// https://dev.to/henrykeys/don-t-use-transactional-in-tests-40eb

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ProyectoService proyectoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    HistorialService historialService;

    @Autowired
    TareaRepository tareaRepository;

    Map<String, Long> addUsuarioTareasBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");

        // Añadimos un usuario a la base de datos
        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);

        // Y añadimos dos tareas asociadas a ese usuario
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Lavar coche");
        tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Renovar DNI");

        // Devolvemos los ids del usuario y de la primera tarea añadida
        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioNuevo.getId());
        ids.put("tareaId", tarea1.getId());
        return ids;
    }

    @Test
    public void testNuevaTareaUsuario() {
        // GIVEN
        // Un usuario en la BD

        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        // WHEN
        // creamos una nueva tarea asociada al usuario,
        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        // THEN
        // al recuperar la lista de tareas del usuario, la nueva tarea
        // está en la lista de tareas del usuario.

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);

        assertThat(tareas).hasSize(3);
        assertThat(tareas).contains(nuevaTarea);
    }

    @Test
    public void testBuscarTarea() {
        // GIVEN
        // Una tarea en la BD

        Long tareaId = addUsuarioTareasBD().get("tareaId");

        // WHEN
        // recuperamos una tarea de la base de datos a partir de su ID,

        TareaData lavarCoche = tareaService.findById(tareaId);

        // THEN
        // los datos de la tarea recuperada son correctos.

        assertThat(lavarCoche).isNotNull();
        assertThat(lavarCoche.getTitulo()).isEqualTo("Lavar coche");
    }

    @Test
    public void testModificarTarea() {
        // GIVEN
        // Un usuario y una tarea en la BD

        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        // WHEN
        // modificamos la tarea correspondiente al identificador,

        tareaService.modificaTarea(tareaId, "Limpiar los cristales del coche", null, Estado.IN_PROGRESS, null);

        // THEN
        // al buscar por el identificador en la base de datos se devuelve la tarea
        // modificada

        TareaData tareaBD = tareaService.findById(tareaId);
        assertThat(tareaBD.getTitulo()).isEqualTo("Limpiar los cristales del coche");

        // y el usuario tiene también esa tarea modificada.
        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);
        assertThat(tareas).contains(tareaBD);
    }

    @Test
    public void testBorrarTarea() {
        // GIVEN
        // Un usuario y una tarea en la BD

        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        // WHEN
        // borramos la tarea correspondiente al identificador,

        tareaService.borraTarea(tareaId);

        // THEN
        // la tarea ya no está en la base de datos ni en las tareas del usuario.

        assertThat(tareaService.findById(tareaId)).isNull();

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);
        assertThat(tareas).hasSize(1);
    }

    @Test
    public void asignarEtiquetaATarea() {

        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        assertThat(tareaService.usuarioContieneTarea(usuarioId, tareaId)).isTrue();
    }

    @Test
    public void tareaNuevaNoTienePrioridad() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        assertThat(nuevaTarea.getPrioridad()).isNull();
    }

    @Test
    public void tareaCambiaPrioridad() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");
        nuevaTarea.setPrioridad(Prioridad.ALTO);

        assertThat(nuevaTarea.getPrioridad()).isEqualTo(Prioridad.ALTO);
    }

    @Test
    public void tareaPierdePrioridad() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");
        nuevaTarea.setPrioridad(Prioridad.ALTO);

        nuevaTarea.setPrioridad(null);

        assertThat(nuevaTarea.getPrioridad()).isNull();
    }

    @Test
    public void nuevaTareaUsuarioCreaTareaConEstadoTodo() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        assertThat(nuevaTarea.getEstado()).isEqualTo(Estado.TODO);
    }

    @Test
    public void modificarTareaActualizaEstado() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        TareaData tarea = tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.DONE, null);

        assertThat(tarea.getEstado()).isEqualTo(Estado.DONE);
    }

    @Test
    public void modificarTareaSinEstadoMantieneElEstadoActual() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.IN_PROGRESS);

        TareaData tarea = tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null);

        assertThat(tarea.getEstado()).isEqualTo(Estado.IN_PROGRESS);
    }

    @Test
    public void cambiarEstadoTarea() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.DONE);
    }

    @Test
    public void cambiarEstadoTareaInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> tareaService.cambiaEstadoTarea(999L, Estado.DONE))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void allTareasUsuarioPorEstado() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tareaEnProgreso = tareaService.nuevaTareaUsuario(usuarioId, "Tarea en progreso");
        tareaService.cambiaEstadoTarea(tareaEnProgreso.getId(), Estado.IN_PROGRESS);

        List<TareaData> tareas = tareaService.allTareasUsuarioPorEstado(usuarioId, Estado.IN_PROGRESS);

        assertThat(tareas).hasSize(1);
        assertThat(tareas.get(0).getTitulo()).isEqualTo("Tarea en progreso");
    }

    @Test
    public void allTareasUsuarioSeOrdenaPorProyecto() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        TareaData tareaRenovarDni = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(tarea -> tarea.getTitulo().equals("Renovar DNI"))
                .findFirst()
                .orElseThrow(IllegalStateException::new);

        ProyectoData proyectoZeta = proyectoService.crearProyectoConNombre("Zeta");
        proyectoService.moverTarea(tareaRenovarDni.getId(), proyectoZeta.getId());

        ProyectoData proyectoAlfa = proyectoService.crearProyectoConNombre("Alfa");
        proyectoService.moverTarea(tareaLavarCocheId, proyectoAlfa.getId());

        tareaService.nuevaTareaUsuario(usuarioId, "Tarea sin proyecto");

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);

        assertThat(tareas).extracting(TareaData::getTitulo)
                .containsExactly("Lavar coche", "Renovar DNI", "Tarea sin proyecto");
        assertThat(tareas)
                .extracting(tarea -> tarea.getProyecto() != null ? tarea.getProyecto().getNombre() : null)
                .containsExactly("Alfa", "Zeta", null);
    }

    @Test
    public void nuevaTareaUsuarioConColor() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS", ColorTarea.AZUL);

        assertThat(nuevaTarea.getColor()).isEqualTo(ColorTarea.AZUL);
    }

    @Test
    public void nuevaTareaUsuarioSinColor() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        assertThat(nuevaTarea.getColor()).isNull();
    }

    @Test
    public void modificarTareaActualizaColor() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        TareaData tarea = tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.TODO, ColorTarea.VERDE);

        assertThat(tarea.getColor()).isEqualTo(ColorTarea.VERDE);
        assertThat(tareaService.findById(tareaId).getColor()).isEqualTo(ColorTarea.VERDE);
    }

    @Test
    public void modificarTareaQuitaColor() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.TODO, ColorTarea.VERDE);

        TareaData tarea = tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.TODO, null);

        assertThat(tarea.getColor()).isNull();
        assertThat(tareaService.findById(tareaId).getColor()).isNull();
    }


    private LocalDate aLocalDate(Date fecha) {
        return new java.util.Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private Date fecha(int anio, int mes, int dia) {
        return Date.from(LocalDate.of(anio, mes, dia).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    @Test
    public void nuevaTareaConFechaLimite() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Preparar entrega", null, fecha(2026, 12, 15));

        assertThat(nuevaTarea.getFechaLimite()).isNotNull();
        TareaData tareaBD = tareaService.findById(nuevaTarea.getId());
        assertThat(aLocalDate(tareaBD.getFechaLimite())).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    public void nuevaTareaSinFechaLimite() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Sin fecha", null, null);

        assertThat(nuevaTarea.getFechaLimite()).isNull();
        assertThat(tareaService.findById(nuevaTarea.getId()).getFechaLimite()).isNull();
    }

    @Test
    public void modificarTareaActualizaFechaLimite() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, fecha(2027, 1, 10), true);

        assertThat(aLocalDate(tareaService.findById(tareaId).getFechaLimite()))
                .isEqualTo(LocalDate.of(2027, 1, 10));
    }

    @Test
    public void modificarTareaQuitaFechaLimite() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, fecha(2027, 1, 10), true);

        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, true);

        assertThat(tareaService.findById(tareaId).getFechaLimite()).isNull();
    }

    @Test
    public void modificarTareaSinTocarFechaMantieneLaFecha() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, fecha(2027, 1, 10), true);

        tareaService.modificaTarea(tareaId, "Limpiar coche", null, null, null);

        assertThat(aLocalDate(tareaService.findById(tareaId).getFechaLimite()))
                .isEqualTo(LocalDate.of(2027, 1, 10));
    }
    @Test
    public void filtrarTareasPorPrioridadAlta() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData alta = tareaService.nuevaTareaUsuario(usuarioId, "Tarea alta");
        tareaService.modificaTarea(alta.getId(), "Tarea alta", Prioridad.ALTO, Estado.TODO, null);

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(usuarioId, null, "ALTO", "ID");

        assertThat(tareas).extracting(TareaData::getTitulo).contains("Tarea alta");
    }

    @Test
    public void filtrarTareasSinPrioridad() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData conPrioridad = tareaService.nuevaTareaUsuario(usuarioId, "Con prioridad");
        tareaService.modificaTarea(conPrioridad.getId(), "Con prioridad", Prioridad.ALTO, Estado.TODO, null);

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(usuarioId, null, "SIN_PRIORIDAD", "ID");

        assertThat(tareas).extracting(TareaData::getTitulo)
                .contains("Lavar coche", "Renovar DNI")
                .doesNotContain("Con prioridad");
    }

    @Test
    public void ordenarTareasPorPrioridad() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData baja = tareaService.nuevaTareaUsuario(usuarioId, "Baja");
        tareaService.modificaTarea(baja.getId(), "Baja", Prioridad.BAJO, Estado.TODO, null);

        TareaData media = tareaService.nuevaTareaUsuario(usuarioId, "Media");
        tareaService.modificaTarea(media.getId(), "Media", Prioridad.MEDIO, Estado.TODO, null);

        TareaData alta = tareaService.nuevaTareaUsuario(usuarioId, "Alta");
        tareaService.modificaTarea(alta.getId(), "Alta", Prioridad.ALTO, Estado.TODO, null);

        TareaData critica = tareaService.nuevaTareaUsuario(usuarioId, "Crítica");
        tareaService.modificaTarea(critica.getId(), "Crítica", Prioridad.CRITICO, Estado.TODO, null);

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(
                usuarioId, null, null, "PRIORIDAD");

        assertThat(tareas.get(0).getPrioridad()).isEqualTo(Prioridad.CRITICO);
        assertThat(tareas.get(1).getPrioridad()).isEqualTo(Prioridad.ALTO);
        assertThat(tareas.get(2).getPrioridad()).isEqualTo(Prioridad.MEDIO);
        assertThat(tareas.get(3).getPrioridad()).isEqualTo(Prioridad.BAJO);
        assertThat(tareas.get(4).getPrioridad()).isNull();
        assertThat(tareas.get(5).getPrioridad()).isNull();
    }

    @Test
    public void ordenarTareasPorTituloEId() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Zeta");
        tareaService.nuevaTareaUsuario(usuarioId, "Alfa");

        List<TareaData> porTitulo = tareaService.allTareasUsuarioFiltradas(usuarioId, null, null, "TITULO");
        assertThat(porTitulo).extracting(TareaData::getTitulo).containsExactly("Alfa", "Lavar coche", "Renovar DNI", "Zeta");

        List<TareaData> porId = tareaService.allTareasUsuarioFiltradas(usuarioId, null, null, "ID");
        assertThat(porId).extracting(TareaData::getId).isSorted();
    }

    @Test
    public void combinarEstadoPrioridadYOrden() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData alta = tareaService.nuevaTareaUsuario(usuarioId, "Tarea combinada");
        tareaService.modificaTarea(alta.getId(), "Tarea combinada", Prioridad.ALTO, Estado.IN_PROGRESS, null);

        TareaData baja = tareaService.nuevaTareaUsuario(usuarioId, "Otra en progreso");
        tareaService.modificaTarea(baja.getId(), "Otra en progreso", Prioridad.BAJO, Estado.IN_PROGRESS, null);

        TareaData pendienteAlta = tareaService.nuevaTareaUsuario(usuarioId, "Pendiente alta");
        tareaService.modificaTarea(pendienteAlta.getId(), "Pendiente alta", Prioridad.ALTO, Estado.TODO, null);

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(usuarioId, Estado.IN_PROGRESS, "ALTO", "TITULO");

        assertThat(tareas).extracting(TareaData::getTitulo).containsExactly("Tarea combinada");
        assertThat(tareas).extracting(TareaData::getTitulo).contains("Tarea combinada").doesNotContain("Pendiente alta");
    }
  
    @Test
    public void porcentajeTareasCompletadas() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        assertThat(tareaService.porcentajeTareasCompletadas(usuarioId)).isZero();

        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        assertThat(tareaService.porcentajeTareasCompletadas(usuarioId)).isEqualTo(50);

        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.TODO);
        tareaService.nuevaTareaUsuario(usuarioId, "Tercera tarea");
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);
        assertThat(tareaService.porcentajeTareasCompletadas(usuarioId)).isEqualTo(33);
    }

    @Test
    public void porcentajeTareasCompletadasSinTareasEsCien() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("sin-tareas@ua");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();

        assertThat(tareaService.porcentajeTareasCompletadas(usuarioId)).isEqualTo(100);
    }

    @Test
    public void porcentajeTareasCompletadasConTodasTerminadasEsCien() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        tareaService.allTareasUsuario(usuarioId).forEach(tarea ->
                tareaService.cambiaEstadoTarea(tarea.getId(), Estado.DONE));

        assertThat(tareaService.porcentajeTareasCompletadas(usuarioId)).isEqualTo(100);
    }

    @Test
    public void archivarTareaFinalizada() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);

        TareaData tarea = tareaService.archivaTarea(tareaId);

        assertThat(tarea.isArchivada()).isTrue();
        assertThat(tareaService.findById(tareaId).isArchivada()).isTrue();
    }

    @Test
    public void archivarTareaNoFinalizadaLanzaExcepcion() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        assertThatThrownBy(() -> tareaService.archivaTarea(tareaId))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void desarchivarTarea() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);
        tareaService.archivaTarea(tareaId);

        TareaData tarea = tareaService.desarchivaTarea(tareaId);

        assertThat(tarea.isArchivada()).isFalse();
        assertThat(tareaService.findById(tareaId).isArchivada()).isFalse();
    }

    @Test
    public void allTareasUsuarioFiltradasExcluyeArchivadas() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);
        tareaService.archivaTarea(tareaId);

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(
                ids.get("usuarioId"), null, null, null);

        assertThat(tareas).hasSize(1);
        assertThat(tareas.get(0).getId()).isNotEqualTo(tareaId);
    }

    @Test
    public void allTareasUsuarioArchivadas() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);
        tareaService.archivaTarea(tareaId);

        List<TareaData> archivadas = tareaService.allTareasUsuarioArchivadas(ids.get("usuarioId"));

        assertThat(archivadas).hasSize(1);
        assertThat(archivadas.get(0).getId()).isEqualTo(tareaId);
    }

    @Test
    public void porcentajeTareasCompletadasExcluyeArchivadas() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long tareaId = ids.get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);
        tareaService.archivaTarea(tareaId);

        int porcentaje = tareaService.porcentajeTareasCompletadas(ids.get("usuarioId"));

        assertThat(porcentaje).isZero();
    }

    @Test
    public void ordenarTareasPorVencimiento() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Sin fecha");
        tareaService.nuevaTareaUsuario(usuarioId, "Lejana", null, fecha(2026, 12, 31));
        tareaService.nuevaTareaUsuario(usuarioId, "Próxima", null, fecha(2026, 12, 10));

        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(usuarioId, null, null, "VENCIMIENTO");

        assertThat(tareas.get(0).getTitulo()).isEqualTo("Próxima");
        assertThat(tareas.get(1).getTitulo()).isEqualTo("Lejana");
        assertThat(tareas.subList(2, tareas.size()))
                .extracting(TareaData::getFechaLimite)
                .containsOnlyNulls();
    }

    @Test
    public void nuevaTareaRegistraCreacion() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Nueva tarea");

        assertThat(tarea.getFechaCreacion()).isNotNull();
        assertThat(tarea.getFechaUltimaModificacion()).isNotNull();

        List<HistorialData> historial = historialService.historialTarea(tarea.getId());
        assertThat(historial).hasSize(1);
        assertThat(historial.get(0).getTipo()).isEqualTo(TipoHistorial.CREACION);
    }

    @Test
    public void modificarTituloRegistraHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Título nuevo", null, null, null);

        List<HistorialData> historial = historialService.historialTarea(tareaId);
        assertThat(historial).extracting(HistorialData::getTipo).contains(TipoHistorial.TITULO);
        assertThat(historial).extracting(HistorialData::getDescripcion)
                .anyMatch(descripcion -> descripcion.contains("Lavar coche")
                        && descripcion.contains("Título nuevo"));
    }

    @Test
    public void modificarEstadoRegistraHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.IN_PROGRESS, null);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.ESTADO);
    }

    @Test
    public void modificarPrioridadYColorRegistranHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Lavar coche", Prioridad.ALTO, Estado.TODO, ColorTarea.AZUL);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.PRIORIDAD, TipoHistorial.COLOR);
    }

    @Test
    public void modificarFechaLimiteRegistraHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null,
                fecha(2026, 12, 15), true);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.FECHA_LIMITE);
    }

    @Test
    public void modificarSinCambiosNoRegistraHistorial() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Sin cambios");
        int entradasAntes = historialService.historialTarea(tarea.getId()).size();
        long fechaAntes = tareaService.findById(tarea.getId()).getFechaUltimaModificacion().getTime();

        tareaService.modificaTarea(tarea.getId(), "Sin cambios", null, null, null);

        assertThat(historialService.historialTarea(tarea.getId())).hasSize(entradasAntes);
        assertThat(tareaService.findById(tarea.getId()).getFechaUltimaModificacion().getTime())
                .isEqualTo(fechaAntes);
    }

    @Test
    public void cambiarEstadoRegistraHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.ESTADO);
    }

    @Test
    public void archivarYDesarchivarRegistranHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.cambiaEstadoTarea(tareaId, Estado.DONE);

        tareaService.archivaTarea(tareaId);
        tareaService.desarchivaTarea(tareaId);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.ARCHIVADO, TipoHistorial.DESARCHIVADO);
    }

    @Test
    public void borrarTareaBorraHistorial() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Con historial");

        tareaService.borraTarea(tarea.getId());

        assertThat(historialService.historialTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void fechaUltimaModificacionSeActualiza() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        madstodolist.model.Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        Calendar calendario = Calendar.getInstance();
        calendario.clear();
        calendario.set(2020, Calendar.JANUARY, 1, 10, 0, 0);
        Date fechaAntigua = calendario.getTime();
        tarea.setFechaUltimaModificacion(fechaAntigua);
        tareaRepository.save(tarea);

        tareaService.modificaTarea(tareaId, "Título nuevo", null, null, null);

        assertThat(tareaService.findById(tareaId).getFechaUltimaModificacion())
                .isAfter(fechaAntigua);
    }

    @Test
    public void nuevaTareaNoEstaDestacadaPorDefecto() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        assertThat(nuevaTarea.isDestacada()).isFalse();
    }

    @Test
    public void destacarTarea() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        TareaData tarea = tareaService.destacarTarea(tareaId, true);

        assertThat(tarea.isDestacada()).isTrue();
        assertThat(tareaService.findById(tareaId).isDestacada()).isTrue();
    }

    @Test
    public void quitarDestacadoDeTarea() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");
        tareaService.destacarTarea(tareaId, true);

        TareaData tarea = tareaService.destacarTarea(tareaId, false);

        assertThat(tarea.isDestacada()).isFalse();
        assertThat(tareaService.findById(tareaId).isDestacada()).isFalse();
    }

    private Date fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDate.of(anio, mes, dia)
                .atTime(hora, minuto)
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    @Test
    public void tareasDeHoySoloIncluyeFechaHoy() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Hoy", null, fechaHora(2026, 12, 15, 23, 59));
        tareaService.nuevaTareaUsuario(usuarioId, "Ayer", null, fechaHora(2026, 12, 14, 23, 59));
        tareaService.nuevaTareaUsuario(usuarioId, "Mañana", null, fechaHora(2026, 12, 16, 0, 0));
        tareaService.nuevaTareaUsuario(usuarioId, "Sin fecha", null, null);

        List<TareaData> tareas = tareaService.tareasDeHoy(usuarioId, LocalDate.of(2026, 12, 15));

        assertThat(tareas).extracting(TareaData::getTitulo).containsExactly("Hoy");
    }

    @Test
    public void tareasDeHoyExcluyeFinalizadasYArchivadas() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData pendiente = tareaService.nuevaTareaUsuario(usuarioId, "Pendiente", null, fechaHora(2026, 12, 15, 10, 0));

        TareaData finalizada = tareaService.nuevaTareaUsuario(usuarioId, "Finalizada", null, fechaHora(2026, 12, 15, 11, 0));
        tareaService.cambiaEstadoTarea(finalizada.getId(), Estado.DONE);

        TareaData archivada = tareaService.nuevaTareaUsuario(usuarioId, "Archivada", null, fechaHora(2026, 12, 15, 12, 0));
        tareaService.cambiaEstadoTarea(archivada.getId(), Estado.DONE);
        tareaService.archivaTarea(archivada.getId());

        List<TareaData> tareas = tareaService.tareasDeHoy(usuarioId, LocalDate.of(2026, 12, 15));

        assertThat(tareas).extracting(TareaData::getTitulo).containsExactly("Pendiente");
    }
    @Test
    public void tareasDeHoySoloDelUsuarioYOrdenadasPorHora() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Tarde", null, fechaHora(2026, 12, 15, 18, 0));
        tareaService.nuevaTareaUsuario(usuarioId, "Mañana", null, fechaHora(2026, 12, 15, 9, 0));

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        otro = usuarioService.registrar(otro);
        tareaService.nuevaTareaUsuario(otro.getId(), "De otro", null, fechaHora(2026, 12, 15, 10, 0));

        List<TareaData> tareas = tareaService.tareasDeHoy(usuarioId, LocalDate.of(2026, 12, 15));

        assertThat(tareas).extracting(TareaData::getTitulo).containsExactly("Mañana", "Tarde");
    }

    @Test
    public void destacarTareaRegistraHistorial() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.destacarTarea(tareaId, true);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.DESTACADO);
    }


    @Test
    public void asignarTareaACoMiembroDeEquipo() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria@ua");
        maria.setPassword("123");
        maria.setNombre("María");
        Long mariaId = usuarioService.registrar(maria).getId();

        Long equipoId = equipoService.crearEquipo("Equipo A", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        Date fecha = fecha(2026, 12, 15);
        tareaService.modificaTarea(tareaId, "Lavar coche", Prioridad.ALTO, Estado.IN_PROGRESS, ColorTarea.AZUL, fecha, true);

        TareaData asignada = tareaService.asignarTarea(tareaId, usuarioId, mariaId);

        assertThat(asignada.getUsuarioId()).isEqualTo(mariaId);
        assertThat(asignada.getAsignadaPorId()).isEqualTo(usuarioId);
        // El usuario de prueba no tiene nombre, se usa el email como nombre visible
        assertThat(asignada.getAsignadaPorNombre()).isEqualTo("user@ua");
        assertThat(asignada.getTitulo()).isEqualTo("Lavar coche");
        assertThat(asignada.getPrioridad()).isEqualTo(Prioridad.ALTO);
        assertThat(aLocalDate(asignada.getFechaLimite())).isEqualTo(LocalDate.of(2026, 12, 15));

        List<TareaData> tareasOrigen = tareaService.allTareasUsuario(usuarioId);
        List<TareaData> tareasDestino = tareaService.allTareasUsuario(mariaId);
        assertThat(tareasOrigen).extracting(TareaData::getId).doesNotContain(tareaId);
        assertThat(tareasDestino).extracting(TareaData::getId).contains(tareaId);

        List<HistorialData> historial = historialService.historialTarea(tareaId);
        assertThat(historial).extracting(HistorialData::getTipo).contains(TipoHistorial.ASIGNACION);
    }

    @Test
    public void noAsignaTareaASiMismo() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        assertThatThrownBy(() -> tareaService.asignarTarea(tareaId, usuarioId, usuarioId))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("a ti mismo");
    }

    @Test
    public void noAsignaTareaSiNoCompartenEquipo() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        Long otroId = usuarioService.registrar(otro).getId();

        assertThatThrownBy(() -> tareaService.asignarTarea(tareaId, usuarioId, otroId))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("equipo");
    }

    @Test
    public void soloResponsableActualPuedeAsignar() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria2@ua");
        maria.setPassword("123");
        Long mariaId = usuarioService.registrar(maria).getId();

        Long equipoId = equipoService.crearEquipo("Equipo B", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        assertThatThrownBy(() -> tareaService.asignarTarea(tareaId, mariaId, usuarioId))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("responsable actual");
    }

    @Test
    public void nuevaTareaConDuracion() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Con duración", null, null, 90);

        assertThat(tarea.getDuracionMinutos()).isEqualTo(90);
        assertThat(tareaService.findById(tarea.getId()).getDuracionMinutos()).isEqualTo(90);
    }

    @Test
    public void nuevaTareaSinDuracion() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Sin duración");

        assertThat(tarea.getDuracionMinutos()).isNull();
    }

    @Test
    public void modificarTareaActualizaDuracion() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null,
                null, false, 120, true);

        assertThat(tareaService.findById(tareaId).getDuracionMinutos()).isEqualTo(120);
    }

    @Test
    public void modificarTareaQuitaDuracion() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Con duración", null, null, 90);

        tareaService.modificaTarea(tarea.getId(), "Con duración", null, null, null,
                null, false, null, true);

        assertThat(tareaService.findById(tarea.getId()).getDuracionMinutos()).isNull();
    }

    @Test
    public void modificarDuracionRegistraHistorial() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Con duración", null, null, 90);

        tareaService.modificaTarea(tarea.getId(), "Con duración", null, null, null,
                null, false, 120, true);

        assertThat(historialService.historialTarea(tarea.getId()))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.DURACION);
    }

    @Test
    public void planificarTareaAsignaFechaYHoraYSePersiste() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Date fecha = fechaHora(2026, 12, 9, 10, 30);

        TareaData planificada = tareaService.planificarTarea(ids.get("tareaId"), fecha);

        assertThat(planificada.getFechaPlanificada()).isEqualTo(fecha);
        assertThat(tareaService.findById(ids.get("tareaId")).getFechaPlanificada()).isEqualTo(fecha);
    }

    @Test
    public void desplanificarTareaQuitaFechaYHora() {
        Map<String, Long> ids = addUsuarioTareasBD();
        tareaService.planificarTarea(ids.get("tareaId"), fechaHora(2026, 12, 9, 10, 30));

        TareaData desplanificada = tareaService.desplanificarTarea(ids.get("tareaId"));

        assertThat(desplanificada.getFechaPlanificada()).isNull();
        assertThat(tareaService.findById(ids.get("tareaId")).getFechaPlanificada()).isNull();
    }

    @Test
    public void tareasPlanificadasDiaDevuelveSoloLasDelDiaOrdenadasPorHora() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1 = ids.get("tareaId");
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "Otra tarea");
        TareaData tareaOtroDia = tareaService.nuevaTareaUsuario(usuarioId, "Otro día");

        tareaService.planificarTarea(tarea1, fechaHora(2026, 12, 9, 10, 30));
        tareaService.planificarTarea(tarea2.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.planificarTarea(tareaOtroDia.getId(), fechaHora(2026, 12, 10, 9, 0));

        List<TareaData> tareas = tareaService.tareasPlanificadasDia(usuarioId, LocalDate.of(2026, 12, 9));

        assertThat(tareas).extracting(TareaData::getTitulo)
                .containsExactly("Otra tarea", "Lavar coche");
    }

    @Test
    public void resumenPlanificadorSumaMinutosPlanificadosYCompletados() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 1", null, null, 60);
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 2", null, null, 30);
        TareaData tarea3 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 3", null, null, 90);

        tareaService.planificarTarea(tarea1.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.planificarTarea(tarea2.getId(), fechaHora(2026, 12, 9, 10, 0));
        tareaService.planificarTarea(tarea3.getId(), fechaHora(2026, 12, 9, 11, 0));
        tareaService.cambiaEstadoTarea(tarea1.getId(), Estado.DONE);

        ResumenPlanificador resumen = tareaService.resumenPlanificador(usuarioId, LocalDate.of(2026, 12, 9));

        assertThat(resumen.getMinutosPlanificados()).isEqualTo(180);
        assertThat(resumen.getMinutosCompletados()).isEqualTo(60);
        assertThat(resumen.getMinutosRestantes()).isEqualTo(120);
        assertThat(resumen.getMinutosJornada()).isEqualTo(840);
        assertThat(resumen.getMinutosLibres()).isEqualTo(660);
        assertThat(resumen.getMinutosExcedidos()).isZero();
        assertThat(resumen.getPorcentaje()).isEqualTo(33);
    }

    @Test
    public void resumenPlanificadorUsaElHorarioDelUsuario() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea", null, null, 60);

        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(18, 0));
        tareaService.planificarTarea(tarea.getId(), fechaHora(2026, 12, 9, 10, 0));

        ResumenPlanificador resumen = tareaService.resumenPlanificador(usuarioId, LocalDate.of(2026, 12, 9));

        assertThat(resumen.getMinutosJornada()).isEqualTo(540);
        assertThat(resumen.getMinutosLibres()).isEqualTo(480);
        assertThat(resumen.getMinutosExcedidos()).isZero();
    }

    @Test
    public void resumenPlanificadorCalculaMinutosExcedidos() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 1", null, null, 600);
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea 2", null, null, 300);

        tareaService.planificarTarea(tarea1.getId(), fechaHora(2026, 12, 9, 8, 0));
        tareaService.planificarTarea(tarea2.getId(), fechaHora(2026, 12, 9, 9, 0));

        ResumenPlanificador resumen = tareaService.resumenPlanificador(usuarioId, LocalDate.of(2026, 12, 9));

        assertThat(resumen.getMinutosPlanificados()).isEqualTo(900);
        assertThat(resumen.getMinutosJornada()).isEqualTo(840);
        assertThat(resumen.getMinutosLibres()).isZero();
        assertThat(resumen.getMinutosExcedidos()).isEqualTo(60);
    }

    @Test
    public void analizarPlanificacionDetectaSolapamientosYFueraDeHorario() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        TareaData antes = tareaService.nuevaTareaUsuario(usuarioId, "Antes", null, null, 60);
        TareaData primera = tareaService.nuevaTareaUsuario(usuarioId, "Primera", null, null, 60);
        TareaData segunda = tareaService.nuevaTareaUsuario(usuarioId, "Segunda", null, null, 60);
        TareaData solapada = tareaService.nuevaTareaUsuario(usuarioId, "Solapada", null, null, 60);
        TareaData despues = tareaService.nuevaTareaUsuario(usuarioId, "Después", null, null, 60);

        tareaService.planificarTarea(antes.getId(), fechaHora(2026, 12, 9, 7, 0));
        tareaService.planificarTarea(primera.getId(), fechaHora(2026, 12, 9, 8, 0));
        tareaService.planificarTarea(segunda.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.planificarTarea(solapada.getId(), fechaHora(2026, 12, 9, 9, 30));
        tareaService.planificarTarea(despues.getId(), fechaHora(2026, 12, 9, 21, 30));

        AnalisisPlanificacion analisis = tareaService.analizarPlanificacion(
                usuarioId, LocalDate.of(2026, 12, 9));

        assertThat(analisis.getSolapamientos()).isEqualTo(1);
        assertThat(analisis.getTareasFueraHorario()).isEqualTo(2);
    }
}
