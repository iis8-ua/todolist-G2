package madstodolist.service;

import madstodolist.dto.HistorialData;
import madstodolist.model.Historial;
import madstodolist.model.Tarea;
import madstodolist.model.TipoHistorial;
import madstodolist.repository.HistorialRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class HistorialService {

    @Autowired
    private HistorialRepository historialRepository;

    @Transactional
    public void registrar(Tarea tarea, TipoHistorial tipo, String descripcion) {
        historialRepository.save(new Historial(tarea, tipo, descripcion));
    }

    @Transactional(readOnly = true)
    public List<HistorialData> historialTarea(Long idTarea) {
        return historialRepository.findByTareaIdOrderByFechaAscIdAsc(idTarea).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    private HistorialData toData(Historial historial) {
        HistorialData data = new HistorialData();
        data.setId(historial.getId());
        data.setTareaId(historial.getTarea().getId());
        data.setTipo(historial.getTipo());
        data.setDescripcion(historial.getDescripcion());
        data.setFecha(historial.getFecha());
        return data;
    }
}
