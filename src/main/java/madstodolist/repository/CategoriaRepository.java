package madstodolist.repository;

import madstodolist.model.Categoria;
import madstodolist.model.Usuario;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends CrudRepository<Categoria, Long> {
    List<Categoria> findByUsuarioOrderByNombreAsc(Usuario usuario);
    Optional<Categoria> findByIdAndUsuario(Long id, Usuario usuario);
    boolean existsByUsuarioAndNombreIgnoreCase(Usuario usuario, String nombre);
    Optional<Categoria> findByUsuarioAndNombreIgnoreCase(Usuario usuario, String nombre);
}
