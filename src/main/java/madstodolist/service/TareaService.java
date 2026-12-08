package madstodolist.service;

import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.model.Tarea;
import madstodolist.repository.TareaRepository;
import madstodolist.model.Usuario;
import madstodolist.repository.UsuarioRepository;
import madstodolist.dto.TareaData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.modelmapper.ModelMapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import java.util.stream.Collectors;

@Service
public class TareaService {

    Logger logger = LoggerFactory.getLogger(TareaService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private ModelMapper modelMapper;

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, ColorTarea color) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, color, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, ColorTarea color, Date fechaLimite) {
        logger.debug("Añadiendo tarea " + tituloTarea + " al usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al crear tarea " + tituloTarea);
        }
        Tarea tarea = new Tarea(usuario, tituloTarea);
        tarea.setColor(color);
        tarea.setFechaLimite(fechaLimite);
        tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las tareas del usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }
        // Hacemos uso de Java Stream API para mapear la lista de entidades a DTOs.
        List<TareaData> tareas = usuario.getTareas().stream()
                .map(tarea -> modelMapper.map(tarea, TareaData.class))
                .collect(Collectors.toList());
        tareas.sort(Comparator
                .comparing((TareaData tarea) -> tarea.getProyecto() != null
                        ? tarea.getProyecto().getNombre()
                        : null,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                .thenComparing(Comparator.comparing(TareaData::isDestacada).reversed())
                .thenComparing(TareaData::getId));
        return tareas;
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioFiltradas(Long idUsuario, Estado estado, String prioridad, String orden) {
        List<TareaData> tareas = allTareasUsuario(idUsuario).stream()
                .filter(tarea -> !tarea.isArchivada())
                .collect(Collectors.toList());

        if (estado != null) { //filtrado por estado
            tareas = tareas.stream().filter(t -> t.getEstado() == estado).collect(Collectors.toList());
        }

        if (prioridad != null && !prioridad.isEmpty()) { //filtrado por prioridad
            if ("SIN_PRIORIDAD".equals(prioridad)) { //filtrado para tareas que no tiene prioridad
                tareas = tareas.stream().filter(t -> t.getPrioridad() == null).collect(Collectors.toList());
            } else {
                Prioridad p = Prioridad.valueOf(prioridad);
                tareas = tareas.stream().filter(t -> t.getPrioridad() == p).collect(Collectors.toList());
            }
        }

        if (orden != null && !orden.isEmpty()) { //ordenado de las tareas
            if ("PRIORIDAD".equals(orden)) { //por prioridad (de mas critico a menos)
                Comparator<Prioridad> prioridadOrden = Comparator.nullsLast(Comparator.reverseOrder());
                tareas.sort(Comparator.comparing(TareaData::getPrioridad, prioridadOrden));
            } else if ("TITULO".equals(orden)) {
                tareas.sort(Comparator.comparing(
                        TareaData::getTitulo, String.CASE_INSENSITIVE_ORDER));
            } else if ("ID".equals(orden)) {
                tareas.sort(Comparator.comparing(TareaData::getId));
            } else if ("VENCIMIENTO".equals(orden)) {
                tareas.sort(Comparator.comparing(TareaData::getFechaLimite,
                        Comparator.nullsLast(Comparator.naturalOrder())));
            }
        }

        return tareas;
    }
    private LocalDate toLocalDate(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
    @Transactional(readOnly = true)
    public List<TareaData> tareasDeHoy(Long idUsuario, LocalDate hoy) {
        return allTareasUsuario(idUsuario).stream()
                .filter(tarea -> !tarea.isArchivada()) //quita las tareas archivadas
                .filter(tarea -> tarea.getEstado() != Estado.DONE) //quita las tareas terminadas
                .filter(tarea -> tarea.getFechaLimite() != null && toLocalDate(tarea.getFechaLimite()).equals(hoy)) //quita las que no tiene fecha limite y deja solo las que tienen fecha para hoy
                .sorted(Comparator.comparing(TareaData::getFechaLimite))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TareaData findById(Long tareaId) {
        logger.debug("Buscando tarea " + tareaId);
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        if (tarea == null)
            return null;
        else
            return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor) {
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, nuevoEstado, nuevoColor, null, false);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor, Date fechaLimite, boolean actualizarFechaLimite) {
        logger.debug("Modificando tarea " + idTarea + " - " + nuevoTitulo);
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setTitulo(nuevoTitulo);
        tarea.setPrioridad(nuevaPrioridad);
        if (nuevoEstado != null) {
            tarea.setEstado(nuevoEstado);
        }
        tarea.setColor(nuevoColor);
        if (actualizarFechaLimite) {
            tarea.setFechaLimite(fechaLimite);
        }
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData cambiaEstadoTarea(Long idTarea, Estado nuevoEstado) {
        logger.debug("Cambiando estado de la tarea " + idTarea + " a " + nuevoEstado);
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setEstado(nuevoEstado);
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData archivaTarea(Long idTarea) {
        logger.debug("Archivando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        if (tarea.getEstado() != Estado.DONE) {
            throw new TareaServiceException("Solo se pueden archivar tareas finalizadas");
        }
        tarea.setArchivada(true);
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData desarchivaTarea(Long idTarea) {
        logger.debug("Desarchivando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setArchivada(false);
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioArchivadas(Long idUsuario) {
        return allTareasUsuario(idUsuario).stream()
                .filter(TareaData::isArchivada)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioPorEstado(Long idUsuario, Estado estado) {
        return allTareasUsuario(idUsuario).stream()
                .filter(tarea -> tarea.getEstado() == estado)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public int porcentajeTareasCompletadas(Long idUsuario) {
        List<TareaData> tareas = allTareasUsuario(idUsuario).stream()
                .filter(tarea -> !tarea.isArchivada())
                .collect(Collectors.toList());
        if (tareas.isEmpty()) {
            return 100;
        }
        long completadas = tareas.stream()
                .filter(tarea -> tarea.getEstado() == Estado.DONE)
                .count();
        return (int) (completadas * 100 / tareas.size());
    }

    @Transactional
    public TareaData destacarTarea(Long idTarea, boolean destacada) {
        logger.debug("Cambiando destacado de tarea " + idTarea + " a " + destacada);
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setDestacada(destacada);
        tarea = tareaRepository.save(tarea);
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public void borraTarea(Long idTarea) {
        logger.debug("Borrando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        tareaRepository.delete(tarea);
    }

    @Transactional
    public boolean usuarioContieneTarea(Long usuarioId, Long tareaId) {
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (tarea == null || usuario == null) {
            throw new TareaServiceException("No existe tarea o usuario id");
        }
        return usuario.getTareas().contains(tarea);
    }

    private Tarea findTareaOrThrow(Long idTarea) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        return tarea;
    }
}
