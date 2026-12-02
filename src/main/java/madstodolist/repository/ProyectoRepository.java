package madstodolist.repository;

import madstodolist.model.Proyecto;
import org.springframework.data.repository.CrudRepository;

public interface ProyectoRepository extends CrudRepository<Proyecto, Long> {
}
