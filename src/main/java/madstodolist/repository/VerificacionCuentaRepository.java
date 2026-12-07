package madstodolist.repository;

import madstodolist.model.VerificacionCuenta;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface VerificacionCuentaRepository extends CrudRepository<VerificacionCuenta, Long> {
    Optional<VerificacionCuenta> findByToken(String token);
}
