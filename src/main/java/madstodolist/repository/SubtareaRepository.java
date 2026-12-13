package madstodolist.repository;

import madstodolist.model.Subtarea;
import madstodolist.model.Tarea;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface SubtareaRepository extends CrudRepository<Subtarea, Long> {
    List<Subtarea> findByTareaOrderByIdAsc(Tarea tarea);
}
