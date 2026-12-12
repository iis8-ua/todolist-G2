package madstodolist.service;

import madstodolist.model.Categoria;
import madstodolist.model.ColorTarea;
import madstodolist.model.Equipo;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
import madstodolist.repository.CategoriaRepository;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.SubtareaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.model.Usuario;
import madstodolist.repository.UsuarioRepository;
import madstodolist.dto.AnalisisPlanificacion;
import madstodolist.dto.ResumenPlanificador;
import madstodolist.dto.TareaData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.modelmapper.ModelMapper;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import java.util.stream.Collectors;

@Service
public class TareaService {

    Logger logger = LoggerFactory.getLogger(TareaService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubtareaRepository subtareaRepository;
    @Autowired
    private SubtareaService subtareaService;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private HistorialService historialService;
    @Autowired
    private EquipoService equipoService;
    @Autowired
    private EquipoRepository equipoRepository;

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
        return nuevaTareaUsuario(idUsuario, tituloTarea, color, fechaLimite, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, ColorTarea color, Date fechaLimite,
            Integer duracionMinutos) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, color, fechaLimite, duracionMinutos, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, ColorTarea color, Date fechaLimite,
            Integer duracionMinutos, Long categoriaId) {
        logger.debug("Añadiendo tarea " + tituloTarea + " al usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al crear tarea " + tituloTarea);
        }
        Tarea tarea = new Tarea(usuario, tituloTarea);
        tarea.setColor(color);
        tarea.setFechaLimite(fechaLimite);
        tarea.setDuracionMinutos(duracionMinutos);
        tarea.setCategoria(obtenerCategoriaDeUsuario(categoriaId, idUsuario));
        tareaRepository.save(tarea);
        historialService.registrar(tarea, TipoHistorial.CREACION, "Tarea creada");
        return toData(tarea);
    }

    @Transactional
    public TareaData nuevaTareaEquipo(Long idEquipo, Long idUsuarioCreador, String tituloTarea) {
        return nuevaTareaEquipo(idEquipo, idUsuarioCreador, tituloTarea, null, null);
    }

    @Transactional
    public TareaData nuevaTareaEquipo(Long idEquipo, Long idUsuarioCreador, String tituloTarea,
                                      Prioridad prioridad, Date fechaLimite) {
        if (tituloTarea == null || tituloTarea.trim().isEmpty()) {
            throw new TareaServiceException("La tarea no tiene título");
        }

        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo con id " + idEquipo));
        Usuario creador = usuarioRepository.findById(idUsuarioCreador)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario con id " + idUsuarioCreador));

        if (!equipo.getUsuarios().contains(creador)) {
            throw new TareaServiceException("Solo los miembros del equipo pueden crear tareas");
        }

        Tarea tarea = new Tarea(equipo, creador, tituloTarea.trim());
        tarea.setPrioridad(prioridad);
        tarea.setFechaLimite(fechaLimite);
        tareaRepository.save(tarea);
        historialService.registrar(tarea, TipoHistorial.CREACION,
                "Tarea creada en el equipo " + equipo.getNombre());
        return toData(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaData> tareasEquipo(Long idEquipo, Long idUsuarioSolicitante) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo con id " + idEquipo));
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario con id " + idUsuarioSolicitante));

        if (!equipo.getUsuarios().contains(solicitante)) {
            throw new TareaServiceException("Solo los miembros del equipo pueden ver sus tareas");
        }

        return tareaRepository.findByEquipoIdOrderByFechaCreacionDesc(idEquipo).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    @Transactional
    public TareaData asignarTareaEquipo(Long idEquipo, Long idTarea,
                                        Long idUsuarioAccion, Long idUsuarioDestino) {
        Tarea tarea = obtenerTareaEquipoValidada(idEquipo, idTarea, idUsuarioAccion);
        Equipo equipo = tarea.getEquipo();
        Usuario accion = usuarioRepository.findById(idUsuarioAccion).orElse(null);

        if (idUsuarioDestino == null) {
            throw new TareaServiceException("Debes seleccionar un miembro del equipo");
        }
        if (Objects.equals(idUsuarioAccion, idUsuarioDestino)) {
            throw new TareaServiceException("No puedes asignarte una tarea a ti mismo");
        }

        Usuario destino = usuarioRepository.findById(idUsuarioDestino)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario destino con id " + idUsuarioDestino));

        if (!equipo.getUsuarios().contains(destino)) {
            throw new TareaServiceException("Solo puedes asignar tareas a miembros del mismo equipo");
        }

        tarea.reasignarA(destino);
        tarea.setAsignadaPor(accion);
        tarea.setFechaUltimaModificacion(new Date());
        historialService.registrar(tarea, TipoHistorial.ASIGNACION,
                "Tarea asignada por " + nombreVisible(accion) + " a " + nombreVisible(destino));
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
    }

    @Transactional
    public TareaData actualizaTareaEquipo(Long idEquipo, Long idTarea, Long idUsuarioAccion,
                                          Estado nuevoEstado, Prioridad nuevaPrioridad,
                                          Date nuevaFechaLimite) {
        Tarea tarea = obtenerTareaEquipoValidada(idEquipo, idTarea, idUsuarioAccion);
        boolean cambio = false;

        if (nuevoEstado != null && nuevoEstado != tarea.getEstado()) {
            historialService.registrar(tarea, TipoHistorial.ESTADO,
                    "Estado: " + tarea.getEstado() + " → " + nuevoEstado);
            tarea.setEstado(nuevoEstado);
            cambio = true;
        }

        if (!Objects.equals(tarea.getPrioridad(), nuevaPrioridad)) {
            historialService.registrar(tarea, TipoHistorial.PRIORIDAD,
                    "Prioridad: " + valorPrioridad(tarea.getPrioridad())
                            + " → " + valorPrioridad(nuevaPrioridad));
            tarea.setPrioridad(nuevaPrioridad);
            cambio = true;
        }

        if (!Objects.equals(tarea.getFechaLimite(), nuevaFechaLimite)) {
            historialService.registrar(tarea, TipoHistorial.FECHA_LIMITE,
                    "Fecha límite: " + valorFecha(tarea.getFechaLimite())
                            + " → " + valorFecha(nuevaFechaLimite));
            tarea.setFechaLimite(nuevaFechaLimite);
            cambio = true;
        }

        if (cambio) {
            tarea.setFechaUltimaModificacion(new Date());
            tarea = tareaRepository.save(tarea);
        }
        return toData(tarea);
    }

    @Transactional
    public TareaData asumirTareaEquipo(Long idEquipo, Long idTarea, Long idUsuario) {
        Tarea tarea = obtenerTareaEquipoValidada(idEquipo, idTarea, idUsuario);

        if (tarea.getUsuario() != null) {
            throw new TareaServiceException("La tarea ya tiene responsable");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario con id " + idUsuario));

        tarea.reasignarA(usuario);
        tarea.setAsignadaPor(usuario);
        tarea.setFechaUltimaModificacion(new Date());
        historialService.registrar(tarea, TipoHistorial.ASIGNACION,
                "Tarea asumida por " + nombreVisible(usuario));
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
    }

    @Transactional
    public void eliminarTareaEquipo(Long idEquipo, Long idTarea, Long idUsuarioAccion) {
        Tarea tarea = obtenerTareaEquipoValidada(idEquipo, idTarea, idUsuarioAccion);

        if (!equipoService.puedeGestionarEquipo(idEquipo, idUsuarioAccion)) {
            throw new TareaServiceException("Solo los administradores pueden eliminar tareas del equipo");
        }

        subtareaService.listarSubtareasTarea(idTarea)
                .forEach(subtarea -> subtareaRepository.deleteById(subtarea.getId()));
        tareaRepository.delete(tarea);
    }

    private Tarea obtenerTareaEquipoValidada(Long idEquipo, Long idTarea, Long idUsuarioAccion) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaServiceException("No existe el equipo con id " + idEquipo));
        Usuario accion = usuarioRepository.findById(idUsuarioAccion)
                .orElseThrow(() -> new TareaServiceException("No existe el usuario con id " + idUsuarioAccion));

        if (!equipo.getUsuarios().contains(accion)) {
            throw new TareaServiceException("Solo los miembros del equipo pueden gestionar sus tareas");
        }

        Tarea tarea = findTareaOrThrow(idTarea);
        if (tarea.getEquipo() == null) {
            throw new TareaServiceException("Solo se pueden gestionar tareas de equipo");
        }
        if (!Objects.equals(tarea.getEquipo().getId(), idEquipo)) {
            throw new TareaServiceException("La tarea no pertenece a este equipo");
        }
        return tarea;
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las tareas del usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }
        // Las tareas de equipo se muestran únicamente en el detalle del equipo.
        List<TareaData> tareas = usuario.getTareas().stream()
                .filter(tarea -> tarea.getEquipo() == null)
                .map(this::toData)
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
        return allTareasUsuarioFiltradas(idUsuario, estado, prioridad, orden, null);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioFiltradas(Long idUsuario, Estado estado, String prioridad, String orden, Long categoriaId) {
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

        if (categoriaId != null) {
            if (categoriaId == -1L) {
                tareas = tareas.stream().filter(t -> t.getCategoriaId() == null).collect(Collectors.toList());
            } else {
                tareas = tareas.stream().filter(t -> Objects.equals(t.getCategoriaId(), categoriaId)).collect(Collectors.toList());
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
    public List<TareaData> tareasPlanificadasDia(Long idUsuario, LocalDate dia) {
        Date inicio = Date.from(dia.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date fin = Date.from(dia.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        return tareaRepository.findPlanificadasDia(idUsuario, inicio, fin).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ResumenPlanificador resumenPlanificador(Long idUsuario, LocalDate dia) {
        List<TareaData> tareas = tareasPlanificadasDia(idUsuario, dia);
        int planificados = tareas.stream()
                .map(TareaData::getDuracionMinutos)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        int completados = tareas.stream()
                .filter(tarea -> tarea.getEstado() == Estado.DONE)
                .map(TareaData::getDuracionMinutos)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        int jornada = 0;
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario != null) {
            jornada = (int) Duration.between(usuario.getHoraInicioJornada(),
                    usuario.getHoraFinJornada()).toMinutes();
        }
        return new ResumenPlanificador(planificados, completados, jornada);
    }

    @Transactional(readOnly = true)
    public AnalisisPlanificacion analizarPlanificacion(Long idUsuario, LocalDate dia) {
        List<TareaData> tareas = tareasPlanificadasDia(idUsuario, dia).stream()
                .filter(tarea -> tarea.getEstado() != Estado.DONE)
                .filter(tarea -> tarea.getFechaPlanificada() != null)
                .sorted(Comparator.comparing(TareaData::getFechaPlanificada))
                .collect(Collectors.toList());

        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        LocalTime horaInicio = usuario != null
                ? usuario.getHoraInicioJornada()
                : LocalTime.of(8, 0);
        LocalTime horaFin = usuario != null
                ? usuario.getHoraFinJornada()
                : LocalTime.of(22, 0);
        LocalDateTime inicioJornada = dia.atTime(horaInicio);
        LocalDateTime finJornada = dia.atTime(horaFin);

        int solapamientos = 0;
        int tareasFueraHorario = 0;
        LocalDateTime finAnterior = null;

        for (TareaData tarea : tareas) {
            LocalDateTime inicio = toLocalDateTime(tarea.getFechaPlanificada());
            int duracion = tarea.getDuracionMinutos() != null
                    ? tarea.getDuracionMinutos()
                    : 30;
            LocalDateTime fin = inicio.plusMinutes(duracion);

            if (finAnterior != null && inicio.isBefore(finAnterior)) {
                solapamientos++;
            }
            if (inicio.isBefore(inicioJornada) || fin.isAfter(finJornada)) {
                tareasFueraHorario++;
            }
            if (finAnterior == null || fin.isAfter(finAnterior)) {
                finAnterior = fin;
            }
        }

        return new AnalisisPlanificacion(solapamientos, tareasFueraHorario);
    }

    private LocalDateTime toLocalDateTime(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    @Transactional(readOnly = true)
    public TareaData findById(Long tareaId) {
        logger.debug("Buscando tarea " + tareaId);
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        if (tarea == null)
            return null;
        else
            return toData(tarea);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor) {
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, nuevoEstado, nuevoColor, null, false);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor, Date fechaLimite, boolean actualizarFechaLimite) {
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, nuevoEstado, nuevoColor,
                fechaLimite, actualizarFechaLimite, null, false);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor, Date fechaLimite, boolean actualizarFechaLimite,
            Integer duracionMinutos, boolean actualizarDuracion) {
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, nuevoEstado, nuevoColor,
                fechaLimite, actualizarFechaLimite, duracionMinutos, actualizarDuracion, null, false);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, Prioridad nuevaPrioridad, Estado nuevoEstado,
            ColorTarea nuevoColor, Date fechaLimite, boolean actualizarFechaLimite,
            Integer duracionMinutos, boolean actualizarDuracion,
            Long categoriaId, boolean actualizarCategoria) {
        logger.debug("Modificando tarea " + idTarea + " - " + nuevoTitulo);
        Tarea tarea = findTareaOrThrow(idTarea);
        boolean cambio = false;

        if (!Objects.equals(tarea.getTitulo(), nuevoTitulo)) {
            historialService.registrar(tarea, TipoHistorial.TITULO,
                    "Título: '" + tarea.getTitulo() + "' → '" + nuevoTitulo + "'");
            tarea.setTitulo(nuevoTitulo);
            cambio = true;
        }

        if (!Objects.equals(tarea.getPrioridad(), nuevaPrioridad)) {
            historialService.registrar(tarea, TipoHistorial.PRIORIDAD,
                    "Prioridad: " + valorPrioridad(tarea.getPrioridad()) + " → " + valorPrioridad(nuevaPrioridad));
            tarea.setPrioridad(nuevaPrioridad);
            cambio = true;
        }

        if (nuevoEstado != null && nuevoEstado != tarea.getEstado()) {
            historialService.registrar(tarea, TipoHistorial.ESTADO,
                    "Estado: " + tarea.getEstado() + " → " + nuevoEstado);
            tarea.setEstado(nuevoEstado);
            cambio = true;
        }

        if (!Objects.equals(tarea.getColor(), nuevoColor)) {
            historialService.registrar(tarea, TipoHistorial.COLOR,
                    "Color: " + valorColor(tarea.getColor()) + " → " + valorColor(nuevoColor));
            tarea.setColor(nuevoColor);
            cambio = true;
        }

        if (actualizarFechaLimite && !Objects.equals(tarea.getFechaLimite(), fechaLimite)) {
            historialService.registrar(tarea, TipoHistorial.FECHA_LIMITE,
                    "Fecha límite: " + valorFecha(tarea.getFechaLimite()) + " → " + valorFecha(fechaLimite));
            tarea.setFechaLimite(fechaLimite);
            cambio = true;
        }

        if (actualizarDuracion && !Objects.equals(tarea.getDuracionMinutos(), duracionMinutos)) {
            historialService.registrar(tarea, TipoHistorial.DURACION,
                    "Duración: " + valorDuracion(tarea.getDuracionMinutos()) + " → " + valorDuracion(duracionMinutos));
            tarea.setDuracionMinutos(duracionMinutos);
            cambio = true;
        }

        if (actualizarCategoria) {
            Categoria nuevaCategoria = obtenerCategoriaDeUsuario(categoriaId, tarea.getUsuario().getId());
            Long actualId = tarea.getCategoria() != null ? tarea.getCategoria().getId() : null;
            Long nuevaId = nuevaCategoria != null ? nuevaCategoria.getId() : null;
            if (!Objects.equals(actualId, nuevaId)) {
                tarea.setCategoria(nuevaCategoria);
                cambio = true;
            }
        }

        if (cambio) {
            tarea.setFechaUltimaModificacion(new Date());
        }
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
    }

    @Transactional
    public TareaData cambiaEstadoTarea(Long idTarea, Estado nuevoEstado) {
        logger.debug("Cambiando estado de la tarea " + idTarea + " a " + nuevoEstado);
        Tarea tarea = findTareaOrThrow(idTarea);
        if (nuevoEstado != tarea.getEstado()) {
            historialService.registrar(tarea, TipoHistorial.ESTADO,
                    "Estado: " + tarea.getEstado() + " → " + nuevoEstado);
            tarea.setEstado(nuevoEstado);
            tarea.setFechaUltimaModificacion(new Date());
            tarea = tareaRepository.save(tarea);
        }
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData archivaTarea(Long idTarea) {
        logger.debug("Archivando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        if (tarea.getEstado() != Estado.DONE) {
            throw new TareaServiceException("Solo se pueden archivar tareas finalizadas");
        }
        if (!tarea.isArchivada()) {
            tarea.setArchivada(true);
            tarea.setFechaUltimaModificacion(new Date());
            historialService.registrar(tarea, TipoHistorial.ARCHIVADO, "Tarea archivada");
            tarea = tareaRepository.save(tarea);
        }
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData desarchivaTarea(Long idTarea) {
        logger.debug("Desarchivando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        if (tarea.isArchivada()) {
            tarea.setArchivada(false);
            tarea.setFechaUltimaModificacion(new Date());
            historialService.registrar(tarea, TipoHistorial.DESARCHIVADO, "Tarea desarchivada");
            tarea = tareaRepository.save(tarea);
        }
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
        if (tarea.isDestacada() != destacada) {
            historialService.registrar(tarea, TipoHistorial.DESTACADO,
                    "Destacada: " + (tarea.isDestacada() ? "Sí" : "No") + " → " + (destacada ? "Sí" : "No"));
            tarea.setDestacada(destacada);
            tarea.setFechaUltimaModificacion(new Date());
            tarea = tareaRepository.save(tarea);
        }
        return modelMapper.map(tarea, TareaData.class);
    }

    @Transactional
    public TareaData planificarTarea(Long idTarea, Date fechaPlanificada) {
        logger.debug("Planificando tarea " + idTarea + " para " + fechaPlanificada);
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setFechaPlanificada(fechaPlanificada);
        tarea.setFechaUltimaModificacion(new Date());
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
    }

    @Transactional
    public TareaData desplanificarTarea(Long idTarea) {
        logger.debug("Quitando tarea " + idTarea + " del plan");
        Tarea tarea = findTareaOrThrow(idTarea);
        tarea.setFechaPlanificada(null);
        tarea.setFechaUltimaModificacion(new Date());
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
    }

    @Transactional
    public void borraTarea(Long idTarea) {
        logger.debug("Borrando tarea " + idTarea);
        Tarea tarea = findTareaOrThrow(idTarea);
        subtareaService.listarSubtareasTarea(idTarea).forEach(s -> {
            try {
                subtareaService.eliminar(s.getId(), tarea.getUsuario().getId());
            } catch (TareaServiceException e) {
                subtareaRepository.deleteById(s.getId());
            }
        });
        tareaRepository.delete(tarea);
    }

    @Transactional
    public TareaData asignarTarea(Long idTarea, Long idUsuarioAsignador, Long idUsuarioDestino) {
        logger.debug("Asignando tarea " + idTarea + " de " + idUsuarioAsignador + " a " + idUsuarioDestino);
        Tarea tarea = findTareaOrThrow(idTarea);

        if (tarea.getUsuario() == null || !Objects.equals(tarea.getUsuario().getId(), idUsuarioAsignador)) {
            throw new TareaServiceException("Solo el responsable actual puede asignar la tarea");
        }
        if (idUsuarioDestino == null) {
            throw new TareaServiceException("Debes seleccionar un usuario destinatario");
        }
        if (Objects.equals(idUsuarioAsignador, idUsuarioDestino)) {
            throw new TareaServiceException("No puedes asignarte una tarea a ti mismo");
        }

        Usuario asignador = usuarioRepository.findById(idUsuarioAsignador).orElse(null);
        if (asignador == null) {
            throw new TareaServiceException("No existe el usuario asignador con id " + idUsuarioAsignador);
        }
        Usuario destino = usuarioRepository.findById(idUsuarioDestino).orElse(null);
        if (destino == null) {
            throw new TareaServiceException("No existe el usuario destino con id " + idUsuarioDestino);
        }
        if (!equipoService.compartenEquipo(idUsuarioAsignador, idUsuarioDestino)) {
            throw new TareaServiceException("Solo puedes asignar tareas a miembros con los que compartas un equipo");
        }

        tarea.reasignarA(destino);
        tarea.setAsignadaPor(asignador);
        tarea.setFechaUltimaModificacion(new Date());
        historialService.registrar(tarea, TipoHistorial.ASIGNACION,
                "Tarea asignada por " + nombreVisible(asignador) + " a " + nombreVisible(destino));
        tarea = tareaRepository.save(tarea);
        return toData(tarea);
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

    private String valorPrioridad(Prioridad prioridad) {
        return prioridad == null ? "Sin prioridad" : prioridad.name();
    }

    private String valorColor(ColorTarea color) {
        return color == null ? "Sin color" : color.name();
    }

    private String valorFecha(Date fecha) {
        return fecha == null ? "Sin fecha" : new SimpleDateFormat("dd/MM/yyyy HH:mm").format(fecha);
    }

    private String valorDuracion(Integer minutos) {
        if (minutos == null) {
            return "Sin duración";
        }
        int horas = minutos / 60;
        int resto = minutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        if (resto == 0) {
            return horas + " h";
        }
        return horas + " h " + resto + " min";
    }

    private Categoria obtenerCategoriaDeUsuario(Long categoriaId, Long idUsuario) {
        if (categoriaId == null) {
            return null;
        }
        Categoria categoria = categoriaRepository.findById(categoriaId).orElse(null);
        if (categoria == null) {
            throw new TareaServiceException("La categoría seleccionada no existe");
        }
        if (categoria.getUsuario() == null || !Objects.equals(categoria.getUsuario().getId(), idUsuario)) {
            throw new TareaServiceException("No tienes permiso para usar esa categoría");
        }
        return categoria;
    }

    private String nombreVisible(Usuario usuario) {
        if (usuario == null) {
            return "Usuario";
        }
        if (usuario.getNombre() != null && !usuario.getNombre().trim().isEmpty()) {
            return usuario.getNombre().trim();
        }
        return usuario.getEmail();
    }

    private TareaData toData(Tarea tarea) {
        TareaData data = modelMapper.map(tarea, TareaData.class);
        data.setUsuarioId(tarea.getUsuario() != null ? tarea.getUsuario().getId() : null);
        data.setResponsableNombre(tarea.getUsuario() != null ? nombreVisible(tarea.getUsuario()) : null);

        if (tarea.getEquipo() != null) {
            data.setEquipoId(tarea.getEquipo().getId());
            data.setEquipoNombre(tarea.getEquipo().getNombre());
        } else {
            data.setEquipoId(null);
            data.setEquipoNombre(null);
        }

        if (tarea.getAsignadaPor() != null) {
            data.setAsignadaPorId(tarea.getAsignadaPor().getId());
            data.setAsignadaPorNombre(nombreVisible(tarea.getAsignadaPor()));
        }
        if (tarea.getCategoria() != null) {
            data.setCategoriaId(tarea.getCategoria().getId());
            data.setCategoriaNombre(tarea.getCategoria().getNombre());
            data.setCategoriaColor(tarea.getCategoria().getColor());
        } else {
            data.setCategoriaId(null);
            data.setCategoriaNombre(null);
            data.setCategoriaColor(null);
        }
        data.setSubtareas(subtareaService.listarSubtareasTarea(tarea.getId()));
        data.setProgresoSubtareas(subtareaService.calcularProgreso(tarea.getId()));
        if (tarea.getFechaLimite() != null) {
            data.setFechaLimite(new Date(tarea.getFechaLimite().getTime()));
        }
        if (tarea.getFechaPlanificada() != null) {
            data.setFechaPlanificada(new Date(tarea.getFechaPlanificada().getTime()));
        }
        return data;
    }
}
