package madstodolist.repository;

import madstodolist.model.CuentaExterna;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface CuentaExternaRepository extends CrudRepository<CuentaExterna, Long> {
    Optional<CuentaExterna> findByProviderAndProviderUserId(String provider, String providerUserId);
    Optional<CuentaExterna> findByUsuarioIdAndProvider(Long usuarioId, String provider);
}
