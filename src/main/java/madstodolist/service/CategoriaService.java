package madstodolist.service;

import madstodolist.dto.CategoriaData;
import madstodolist.model.Categoria;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.CategoriaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class CategoriaService {

    public static final List<String> COLORES_DISPONIBLES = Arrays.asList(
            "#E57373", "#FFB74D", "#FFF176", "#81C784", "#64B5F6", "#BA68C8", "#90A4AE", "#4DB6AC"
    );

    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public List<CategoriaData> listarPorUsuario(Long idUsuario) {
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        return categoriaRepository.findByUsuarioOrderByNombreAsc(usuario).stream()
                .map(this::toData)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CategoriaData findById(Long idCategoria) {
        return categoriaRepository.findById(idCategoria).map(this::toData).orElse(null);
    }

    @Transactional(readOnly = true)
    public CategoriaData findByIdAndUsuario(Long idCategoria, Long idUsuario) {
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        return categoriaRepository.findByIdAndUsuario(idCategoria, usuario).map(this::toData).orElse(null);
    }

    @Transactional
    public CategoriaData crear(Long idUsuario, String nombre, String color) {
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        String nombreNormalizado = validarNombre(nombre);
        String colorNormalizado = validarColor(color);

        if (categoriaRepository.existsByUsuarioAndNombreIgnoreCase(usuario, nombreNormalizado)) {
            throw new TareaServiceException("Ya existe una categoría con ese nombre");
        }

        Categoria categoria = new Categoria(usuario, nombreNormalizado, colorNormalizado);
        categoriaRepository.save(categoria);
        return toData(categoria);
    }

    @Transactional
    public CategoriaData editar(Long idCategoria, Long idUsuario, String nombre, String color) {
        Categoria categoria = getCategoriaDeUsuarioOrThrow(idCategoria, idUsuario);
        String nombreNormalizado = validarNombre(nombre);
        String colorNormalizado = validarColor(color);

        Categoria otra = categoriaRepository.findByUsuarioAndNombreIgnoreCase(categoria.getUsuario(), nombreNormalizado).orElse(null);
        if (otra != null && !otra.getId().equals(categoria.getId())) {
            throw new TareaServiceException("Ya existe una categoría con ese nombre");
        }

        categoria.setNombre(nombreNormalizado);
        categoria.setColor(colorNormalizado);
        categoriaRepository.save(categoria);
        return toData(categoria);
    }

    @Transactional
    public void eliminar(Long idCategoria, Long idUsuario) {
        Categoria categoria = getCategoriaDeUsuarioOrThrow(idCategoria, idUsuario);
        for (Tarea tarea : tareaRepository.findAll()) {
            if (tarea.getCategoria() != null && idCategoria.equals(tarea.getCategoria().getId())) {
                tarea.setCategoria(null);
            }
        }
        categoriaRepository.delete(categoria);
    }

    public List<String> coloresDisponibles() {
        return COLORES_DISPONIBLES;
    }

    private Categoria getCategoriaDeUsuarioOrThrow(Long idCategoria, Long idUsuario) {
        Usuario usuario = getUsuarioOrThrow(idUsuario);
        Categoria categoria = categoriaRepository.findById(idCategoria).orElse(null);
        if (categoria == null) {
            throw new TareaServiceException("No existe la categoría");
        }
        if (categoria.getUsuario() == null || !categoria.getUsuario().getId().equals(usuario.getId())) {
            throw new TareaServiceException("No tienes permiso para acceder a esta categoría");
        }
        return categoria;
    }

    private Usuario getUsuarioOrThrow(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario no encontrado");
        }
        return usuario;
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new TareaServiceException("El nombre de la categoría es obligatorio");
        }
        String normalizado = nombre.trim();
        if (normalizado.length() > 50) {
            throw new TareaServiceException("El nombre de la categoría es demasiado largo");
        }
        return normalizado;
    }

    private String validarColor(String color) {
        if (color == null || color.trim().isEmpty()) {
            throw new TareaServiceException("El color de la categoría es obligatorio");
        }
        String normalizado = color.trim().toUpperCase();
        if (!HEX_COLOR.matcher(normalizado).matches()) {
            throw new TareaServiceException("El color de la categoría no es válido");
        }
        Set<String> permitidos = new HashSet<String>(COLORES_DISPONIBLES);
        if (!permitidos.contains(normalizado)) {
            // Permitir hex válido aunque no esté en la paleta, para robustez
            return normalizado;
        }
        return normalizado;
    }

    private CategoriaData toData(Categoria categoria) {
        CategoriaData data = modelMapper.map(categoria, CategoriaData.class);
        if (categoria.getUsuario() != null) {
            data.setUsuarioId(categoria.getUsuario().getId());
        }
        return data;
    }
}
