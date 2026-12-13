package madstodolist.repository;

import madstodolist.model.SesionTrabajo;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface SesionTrabajoRepository extends CrudRepository<SesionTrabajo, Long> {

    @Query("SELECT COALESCE(SUM(s.duracionMinutos), 0) FROM SesionTrabajo s WHERE s.tarea.id = :idTarea")
    Long sumaMinutosTarea(@Param("idTarea") Long idTarea);

    @Query("SELECT COALESCE(SUM(s.duracionMinutos), 0) FROM SesionTrabajo s " +
            "WHERE s.usuario.id = :idUsuario AND s.inicio >= :inicio AND s.inicio < :fin")
    Long sumaMinutosDia(@Param("idUsuario") Long idUsuario,
                        @Param("inicio") Date inicio,
                        @Param("fin") Date fin);

    Optional<SesionTrabajo> findFirstByTareaIdAndUsuarioIdAndInicioAndFin(
            Long tareaId, Long usuarioId, Date inicio, Date fin);

    List<SesionTrabajo> findByTareaIdOrderByInicioDesc(Long idTarea);
}
