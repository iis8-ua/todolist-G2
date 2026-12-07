package madstodolist.repository;

import madstodolist.model.Comentario;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    ComentarioRepository comentarioRepository;

    @Autowired
    EntityManager entityManager;

    @Test
    public void crearComentario() {
        Usuario usuario = new Usuario("user@ua");
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        Comentario comentario = new Comentario(tarea, usuario, "Primer comentario");

        assertThat(comentario.getTexto()).isEqualTo("Primer comentario");
        assertThat(comentario.getTarea()).isEqualTo(tarea);
        assertThat(comentario.getUsuario()).isEqualTo(usuario);
        assertThat(comentario.getFechaCreacion()).isNotNull();
    }

    @Test
    @Transactional
    public void guardarComentarioEnBaseDatos() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        Comentario comentario = new Comentario(tarea, usuario, "Primer comentario");
        comentarioRepository.save(comentario);

        assertThat(comentario.getId()).isNotNull();
        assertThat(comentario.getFechaCreacion()).isNotNull();

        Comentario comentarioBD = comentarioRepository.findById(comentario.getId()).orElse(null);
        assertThat(comentarioBD.getTexto()).isEqualTo("Primer comentario");
        assertThat(comentarioBD.getTarea()).isEqualTo(tarea);
        assertThat(comentarioBD.getUsuario()).isEqualTo(usuario);
        assertThat(comentarioBD.getFechaCreacion()).isNotNull();
    }

    @Test
    @Transactional
    public void comentariosDeUnaTareaSeRecuperanOrdenadosPorFecha() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        Comentario primero = new Comentario(tarea, usuario, "Primero");
        comentarioRepository.save(primero);
        Comentario segundo = new Comentario(tarea, usuario, "Segundo");
        comentarioRepository.save(segundo);

        List<Comentario> comentarios = comentarioRepository.findByTareaIdOrderByFechaCreacionAscIdAsc(tarea.getId());

        assertThat(comentarios).hasSize(2);
        assertThat(comentarios.get(0).getTexto()).isEqualTo("Primero");
        assertThat(comentarios.get(1).getTexto()).isEqualTo("Segundo");
    }

    @Test
    @Transactional
    public void borrarTareaBorraSusComentarios() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        Comentario comentario1 = new Comentario(tarea, usuario, "Primero");
        Comentario comentario2 = new Comentario(tarea, usuario, "Segundo");
        comentarioRepository.save(comentario1);
        comentarioRepository.save(comentario2);

        tareaRepository.delete(tarea);
        entityManager.flush();
        entityManager.clear();

        assertThat(comentarioRepository.findById(comentario1.getId())).isEmpty();
        assertThat(comentarioRepository.findById(comentario2.getId())).isEmpty();
        assertThat(comentarioRepository.count()).isZero();
    }
}
