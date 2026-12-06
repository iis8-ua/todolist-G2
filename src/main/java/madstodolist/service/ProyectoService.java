package madstodolist.service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import madstodolist.dto.ProyectoData;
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

    @Autowired
    private ModelMapper modelMapper;

    @Transactional
    public void crearProyecto(List<TareaData> tareas) {
        if (tareas == null || tareas.isEmpty()) {
            throw new ProyectoVacioException();
        }

        Proyecto proyecto = new Proyecto();
        proyecto.setNombre("Proyecto");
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

    @Transactional(readOnly = true)
    public List<ProyectoData> findAll() {
        return proyectoRepository.findAll().stream()
                .map(proyecto -> modelMapper.map(proyecto, ProyectoData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public ProyectoData crearProyectoConNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new ProyectoServiceException("El nombre del proyecto no puede estar vacío");
        }
        Proyecto proyecto = new Proyecto(nombre.trim());
        proyecto = proyectoRepository.save(proyecto);
        return modelMapper.map(proyecto, ProyectoData.class);
    }

    @Transactional
    public void moverTarea(Long tareaId, Long proyectoDestinoId) {
        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new ProyectoServiceException("No existe la tarea con id " + tareaId));

        if (proyectoDestinoId == null) {
            Proyecto proyectoAnterior = tarea.getProyecto();
            tarea.setProyecto(null);
            tareaRepository.save(tarea);
            if (proyectoAnterior != null && proyectoAnterior.getTareas().isEmpty()) {
                proyectoRepository.delete(proyectoAnterior);
            }
            return;
        }

        Proyecto proyectoDestino = proyectoRepository.findById(proyectoDestinoId)
                .orElseThrow(() -> new ProyectoServiceException(
                        "No existe el proyecto con id " + proyectoDestinoId));
        tarea.setProyecto(proyectoDestino);
        tareaRepository.save(tarea);
    }
}
