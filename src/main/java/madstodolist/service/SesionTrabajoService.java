package madstodolist.service;

import madstodolist.dto.SesionTrabajoData;
import madstodolist.model.SesionTrabajo;
import madstodolist.model.Tarea;
import madstodolist.model.TipoSesion;
import madstodolist.model.Usuario;
import madstodolist.repository.SesionTrabajoRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@Service
public class SesionTrabajoService {

    @Autowired
    private TareaRepository tareaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SesionTrabajoRepository sesionTrabajoRepository;

    @Transactional
    public SesionTrabajoData registrarSesion(Long idTarea, Long idUsuario, Date inicio, Date fin,
                                             TipoSesion tipo) {
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new SesionTrabajoServiceException("No existe la tarea " + idTarea);
        }
        if (tarea.getUsuario() == null || !tarea.getUsuario().getId().equals(idUsuario)) {
            throw new SesionTrabajoServiceException("La tarea no pertenece al usuario autenticado");
        }
        if (inicio == null || fin == null || !fin.after(inicio)) {
            throw new SesionTrabajoServiceException("La fecha de fin debe ser posterior a la de inicio");
        }
        if (tipo == null) {
            throw new SesionTrabajoServiceException("Debes indicar el tipo de sesión");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new SesionTrabajoServiceException("No existe el usuario " + idUsuario);
        }

        long minutos = Math.max(1L, (fin.getTime() - inicio.getTime()) / 60000L);
        SesionTrabajo sesion = new SesionTrabajo(tarea, usuario, inicio, fin, (int) minutos, tipo);
        sesion = sesionTrabajoRepository.save(sesion);
        return toData(sesion);
    }

    @Transactional(readOnly = true)
    public int tiempoRealTarea(Long idTarea) {
        Long suma = sesionTrabajoRepository.sumaMinutosTarea(idTarea);
        return suma == null ? 0 : suma.intValue();
    }

    @Transactional(readOnly = true)
    public int tiempoRealDia(Long idUsuario, LocalDate dia) {
        Date inicio = Date.from(dia.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date fin = Date.from(dia.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Long suma = sesionTrabajoRepository.sumaMinutosDia(idUsuario, inicio, fin);
        return suma == null ? 0 : suma.intValue();
    }

    private SesionTrabajoData toData(SesionTrabajo sesion) {
        SesionTrabajoData data = new SesionTrabajoData();
        data.setId(sesion.getId());
        data.setTareaId(sesion.getTarea().getId());
        data.setUsuarioId(sesion.getUsuario().getId());
        data.setInicio(new Date(sesion.getInicio().getTime()));
        data.setFin(new Date(sesion.getFin().getTime()));
        data.setDuracionMinutos(sesion.getDuracionMinutos());
        data.setTipo(sesion.getTipo());
        return data;
    }
}
