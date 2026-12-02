package madstodolist.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import madstodolist.dto.TareaData;
import madstodolist.model.Proyecto;
import madstodolist.model.Tarea;
import madstodolist.repository.ProyectoRepository;
import madstodolist.repository.TareaRepository;

@Service
public class ProyectoService {

    @Autowired
    private ProyectoRepository proyectoRepository;

    @Autowired
    private TareaRepository tareaRepository;

    @Transactional
    public void crearProyecto(List<TareaData> tareas) {
        if (tareas == null || tareas.isEmpty()) {
            throw new ProyectoVacioException();
        }

        Proyecto proyecto = new Proyecto();
        for (TareaData tareaData : tareas) {
            if (tareaData == null || tareaData.getId() == null) {
                throw new ProyectoServiceException("La tarea no tiene identificador");
            }
            Tarea tarea = tareaRepository.findById(tareaData.getId())
                    .orElseThrow(() -> new ProyectoServiceException(
                            "No existe la tarea con id " + tareaData.getId()));
            if (tarea.getProyecto() != null) {
                throw new ProyectoServiceException(
                        "La tarea con id " + tareaData.getId() + " ya pertenece a un proyecto");
            }
            proyecto.addTarea(tarea);
        }

        proyectoRepository.save(proyecto);
    }

    @Transactional
    public void moverTarea(Long tareaId, Long proyectoDestinoId) {
        throw new UnsupportedOperationException("Pendiente de implementar: mover tarea entre proyectos");
    }
}
