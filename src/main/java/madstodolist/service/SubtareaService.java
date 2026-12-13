package madstodolist.service;

import madstodolist.dto.ProgresoSubtareas;
import madstodolist.dto.SubtareaData;
import madstodolist.model.Subtarea;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
import madstodolist.model.Usuario;
import madstodolist.repository.SubtareaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class SubtareaService {

    @Autowired
    private SubtareaRepository subtareaRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private HistorialService historialService;

    @Autowired
    private ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public List<SubtareaData> listarSubtareasTarea(Long idTarea) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe la tarea con id " + idTarea);
        }
        return subtareaRepository.findByTareaOrderByIdAsc(tarea).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SubtareaData findById(Long idSubtarea) {
        return subtareaRepository.findById(idSubtarea).map(this::toData).orElse(null);
    }

    @Transactional
    public SubtareaData crear(Long idTarea, Long idUsuario, String titulo) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe la tarea con id " + idTarea);
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe");
        }
        if (!Objects.equals(tarea.getUsuario().getId(), idUsuario)) {
            throw new TareaServiceException("Solo el responsable de la tarea puede crear subtareas");
        }
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new TareaServiceException("El título de la subtarea es obligatorio");
        }

        Subtarea subtarea = new Subtarea(tarea, titulo.trim());
        subtareaRepository.save(subtarea);
        historialService.registrar(tarea, TipoHistorial.SUBTAREA_CREADA,
                "Subtarea creada: '" + subtarea.getTitulo() + "'");
        return toData(subtarea);
    }

    @Transactional
    public SubtareaData editar(Long idSubtarea, Long idUsuario, String nuevoTitulo) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea).orElse(null);
        if (subtarea == null) {
            throw new TareaServiceException("No existe la subtarea con id " + idSubtarea);
        }
        Tarea tarea = subtarea.getTarea();
        if (!Objects.equals(tarea.getUsuario().getId(), idUsuario)) {
            throw new TareaServiceException("Solo el responsable de la tarea puede editar sus subtareas");
        }
        if (nuevoTitulo == null || nuevoTitulo.trim().isEmpty()) {
            throw new TareaServiceException("El título de la subtarea es obligatorio");
        }

        subtarea.setTitulo(nuevoTitulo.trim());
        subtareaRepository.save(subtarea);
        historialService.registrar(tarea, TipoHistorial.SUBTAREA_EDITADA,
                "Subtarea editada: '" + subtarea.getTitulo() + "'");
        return toData(subtarea);
    }

    @Transactional
    public void eliminar(Long idSubtarea, Long idUsuario) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea).orElse(null);
        if (subtarea == null) {
            throw new TareaServiceException("No existe la subtarea con id " + idSubtarea);
        }
        Tarea tarea = subtarea.getTarea();
        if (!Objects.equals(tarea.getUsuario().getId(), idUsuario)) {
            throw new TareaServiceException("Solo el responsable de la tarea puede eliminar sus subtareas");
        }

        subtareaRepository.delete(subtarea);
        historialService.registrar(tarea, TipoHistorial.SUBTAREA_ELIMINADA,
                "Subtarea eliminada: '" + subtarea.getTitulo() + "'");
    }

    @Transactional
    public SubtareaData completar(Long idSubtarea, Long idUsuario, boolean completada) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea).orElse(null);
        if (subtarea == null) {
            throw new TareaServiceException("No existe la subtarea con id " + idSubtarea);
        }
        Tarea tarea = subtarea.getTarea();
        if (!Objects.equals(tarea.getUsuario().getId(), idUsuario)) {
            throw new TareaServiceException("Solo el responsable de la tarea puede completar sus subtareas");
        }

        subtarea.setCompletada(completada);
        subtareaRepository.save(subtarea);
        historialService.registrar(tarea, TipoHistorial.SUBTAREA_COMPLETADA,
                "Subtarea " + (completada ? "completada" : "desmarcada") + ": '" + subtarea.getTitulo() + "'");
        return toData(subtarea);
    }

    @Transactional(readOnly = true)
    public ProgresoSubtareas calcularProgreso(Long idTarea) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe la tarea con id " + idTarea);
        }
        List<Subtarea> subtareas = subtareaRepository.findByTareaOrderByIdAsc(tarea);
        int total = subtareas.size();
        int completadas = (int) subtareas.stream().filter(Subtarea::isCompletada).count();
        int porcentaje = total == 0 ? 0 : (completadas * 100) / total;
        return new ProgresoSubtareas(completadas, total, porcentaje);
    }

    private SubtareaData toData(Subtarea subtarea) {
        SubtareaData data = modelMapper.map(subtarea, SubtareaData.class);
        if (subtarea.getTarea() != null) {
            data.setTareaId(subtarea.getTarea().getId());
        }
        return data;
    }
}
