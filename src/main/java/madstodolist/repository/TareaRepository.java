package madstodolist.repository;

import madstodolist.model.Tarea;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface TareaRepository extends CrudRepository<Tarea, Long> {

    @Query("SELECT t FROM Tarea t WHERE t.usuario.id = :idUsuario " +
            "AND t.archivada = false " +
            "AND t.fechaPlanificada >= :inicio " +
            "AND t.fechaPlanificada < :fin " +
            "ORDER BY t.fechaPlanificada")
    List<Tarea> findPlanificadasDia(@Param("idUsuario") Long idUsuario,
                                    @Param("inicio") Date inicio,
                                    @Param("fin") Date fin);

    List<Tarea> findByEquipoIdOrderByFechaCreacionDesc(Long equipoId);

    List<Tarea> findByEquipoIdAndUsuarioId(Long equipoId, Long usuarioId);

    Optional<Tarea> findByIdAndEquipoId(Long id, Long equipoId);
}
