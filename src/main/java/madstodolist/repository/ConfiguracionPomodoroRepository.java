package madstodolist.repository;

import madstodolist.model.ConfiguracionPomodoro;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface ConfiguracionPomodoroRepository extends CrudRepository<ConfiguracionPomodoro, Long> {

    Optional<ConfiguracionPomodoro> findByUsuarioId(Long usuarioId);
}
