package madstodolist.service;

import madstodolist.dto.ComentarioData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ComentarioService comentarioService;

    Map<String, Long> addUsuarioTareaBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario.setNombre("Usuario Ejemplo");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuario.getId());
        ids.put("tareaId", tarea.getId());
        return ids;
    }

    @Test
    public void nuevoComentario() {
        Map<String, Long> ids = addUsuarioTareaBD();

        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Primer comentario");

        assertThat(comentario.getId()).isNotNull();
        assertThat(comentario.getTexto()).isEqualTo("Primer comentario");
        assertThat(comentario.getTareaId()).isEqualTo(ids.get("tareaId"));
        assertThat(comentario.getUsuarioId()).isEqualTo(ids.get("usuarioId"));
        assertThat(comentario.getAutor()).isEqualTo("Usuario Ejemplo");
        assertThat(comentario.getFechaCreacion()).isNotNull();
    }

    @Test
    public void nuevoComentarioVacioLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareaBD();

        assertThatThrownBy(() -> comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "   "))
                .isInstanceOf(ComentarioServiceException.class);
    }

    @Test
    public void comentariosTareaOrdenados() {
        Map<String, Long> ids = addUsuarioTareaBD();

        comentarioService.nuevoComentario(ids.get("tareaId"), ids.get("usuarioId"), "Primero");
        comentarioService.nuevoComentario(ids.get("tareaId"), ids.get("usuarioId"), "Segundo");

        List<ComentarioData> comentarios = comentarioService.comentariosTarea(ids.get("tareaId"));

        assertThat(comentarios).hasSize(2);
        assertThat(comentarios.get(0).getTexto()).isEqualTo("Primero");
        assertThat(comentarios.get(1).getTexto()).isEqualTo("Segundo");
    }

    @Test
    public void modificaComentario() {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Original");

        ComentarioData modificado = comentarioService.modificaComentario(comentario.getId(), "Actualizado");

        assertThat(modificado.getTexto()).isEqualTo("Actualizado");
        assertThat(comentarioService.findById(comentario.getId()).getTexto()).isEqualTo("Actualizado");
    }

    @Test
    public void modificaComentarioVacioLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Original");

        assertThatThrownBy(() -> comentarioService.modificaComentario(comentario.getId(), " "))
                .isInstanceOf(ComentarioServiceException.class);
    }

    @Test
    public void borraComentario() {
        Map<String, Long> ids = addUsuarioTareaBD();
        ComentarioData comentario = comentarioService.nuevoComentario(
                ids.get("tareaId"), ids.get("usuarioId"), "Para borrar");

        comentarioService.borraComentario(comentario.getId());

        assertThat(comentarioService.findById(comentario.getId())).isNull();
        assertThat(comentarioService.comentariosTarea(ids.get("tareaId"))).isEmpty();
    }

    @Test
    public void modificaComentarioInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> comentarioService.modificaComentario(999L, "Texto"))
                .isInstanceOf(ComentarioServiceException.class);
    }

    @Test
    public void borraComentarioInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> comentarioService.borraComentario(999L))
                .isInstanceOf(ComentarioServiceException.class);
    }
}
