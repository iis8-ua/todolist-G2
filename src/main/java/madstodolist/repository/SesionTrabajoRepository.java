package madstodolist.repository;

import madstodolist.model.SesionTrabajo;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

public interface SesionTrabajoRepository extends CrudRepository<SesionTrabajo, Long> {

    @Query("SELECT COALESCE(SUM(s.duracionMinutos), 0) FROM SesionTrabajo s WHERE s.tarea.id = :idTarea")
    Long sumaMinutosTarea(@Param("idTarea") Long idTarea);
}
