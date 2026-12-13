package madstodolist.repository;

import madstodolist.model.Historial;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface HistorialRepository extends CrudRepository<Historial, Long> {

    List<Historial> findByTareaIdOrderByFechaAscIdAsc(Long tareaId);
}
