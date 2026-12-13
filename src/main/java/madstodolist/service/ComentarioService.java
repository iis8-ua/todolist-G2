package madstodolist.service;

import madstodolist.dto.ComentarioData;
import madstodolist.model.Comentario;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.ComentarioRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ComentarioService {

    Logger logger = LoggerFactory.getLogger(ComentarioService.class);

    @Autowired
    private ComentarioRepository comentarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional
    public ComentarioData nuevoComentario(Long idTarea, Long idUsuario, String texto) {
        String textoLimpio = validarTexto(texto);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new ComentarioServiceException("No existe la tarea con id " + idTarea);
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new ComentarioServiceException("No existe el usuario con id " + idUsuario);
        }
        Comentario comentario = new Comentario(tarea, usuario, textoLimpio);
        comentarioRepository.save(comentario);
        return toData(comentario);
    }

    @Transactional(readOnly = true)
    public List<ComentarioData> comentariosTarea(Long idTarea) {
        return comentarioRepository.findByTareaIdOrderByFechaCreacionAscIdAsc(idTarea).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ComentarioData findById(Long idComentario) {
        Comentario comentario = comentarioRepository.findById(idComentario).orElse(null);
        return comentario == null ? null : toData(comentario);
    }

    @Transactional
    public ComentarioData modificaComentario(Long idComentario, String texto) {
        String textoLimpio = validarTexto(texto);
        Comentario comentario = findComentarioOrThrow(idComentario);
        comentario.setTexto(textoLimpio);
        comentarioRepository.save(comentario);
        return toData(comentario);
    }

    @Transactional
    public void borraComentario(Long idComentario) {
        Comentario comentario = findComentarioOrThrow(idComentario);
        comentarioRepository.delete(comentario);
    }

    private Comentario findComentarioOrThrow(Long idComentario) {
        return comentarioRepository.findById(idComentario).orElseThrow(
                () -> new ComentarioServiceException("No existe el comentario con id " + idComentario));
    }

    private String validarTexto(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new ComentarioServiceException("El comentario no puede estar vacío");
        }
        String limpio = texto.trim();
        if (limpio.length() > 500) {
            throw new ComentarioServiceException("El comentario no puede superar los 500 caracteres");
        }
        return limpio;
    }

    private ComentarioData toData(Comentario comentario) {
        ComentarioData data = new ComentarioData();
        data.setId(comentario.getId());
        data.setTexto(comentario.getTexto());
        data.setTareaId(comentario.getTarea().getId());
        data.setUsuarioId(comentario.getUsuario().getId());
        data.setAutor(comentario.getUsuario().getNombre() != null
                ? comentario.getUsuario().getNombre()
                : comentario.getUsuario().getEmail());
        data.setFechaCreacion(comentario.getFechaCreacion());
        return data;
    }
}
