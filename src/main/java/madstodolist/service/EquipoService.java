package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Equipo;
import madstodolist.model.EquipoUsuario;
import madstodolist.model.RolEquipo;
import madstodolist.model.Subtarea;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.SubtareaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class EquipoService {

    @Autowired
    EquipoRepository equipoRepository;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    SubtareaRepository subtareaRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private AlmacenImagenesService almacenImagenesService;

    @Transactional
    public EquipoData crearEquipo(String nombre) {
        return crearEquipo(nombre, null, null);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, Long idCreador) {
        return crearEquipo(nombre, idCreador, null);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, MultipartFile archivoImagen) {
        return crearEquipo(nombre, null, archivoImagen);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, Long idCreador, MultipartFile archivoImagen) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new EquipoServiceException("El equipo no tiene nombre");
        }

        String nombreLimpio = nombre.trim();

        boolean existe = equipoRepository.findAll().stream()
                .anyMatch(equipo -> equipo.getNombre().equalsIgnoreCase(nombreLimpio));

        if (existe) {
            throw new EquipoServiceException("Ya existe un equipo con el nombre " + nombreLimpio);
        }

        Usuario creador = null;
        if (idCreador != null) {
            creador = usuarioRepository.findById(idCreador)
                    .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idCreador));
        }

        String imagen = null;
        try {
            if (archivoImagen != null && !archivoImagen.isEmpty()) {
                imagen = almacenImagenesService.guardar(archivoImagen);
            }
        } catch (ImagenServiceException e) {
            throw new EquipoServiceException(e.getMessage());
        }

        Equipo equipoNuevo = new Equipo(nombreLimpio);
        equipoNuevo.setImagen(imagen);

        if (creador != null) {
            equipoNuevo.setCreador(creador);
            equipoNuevo.addUsuario(creador, RolEquipo.ADMIN);
        }

        try {
            equipoNuevo = equipoRepository.save(equipoNuevo);
        } catch (RuntimeException e) {
            almacenImagenesService.eliminar(imagen);
            throw e;
        }

        return toEquipoData(equipoNuevo);
    }

    @Transactional(readOnly = true)
    public boolean puedeGestionarEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));

        return usuario.isAdministrador()
                || (equipo.getCreador() != null && equipo.getCreador().getId().equals(idUsuario))
                || equipo.getRol(usuario) == RolEquipo.ADMIN;
    }

    @Transactional(readOnly = true)
    public boolean perteneceAlEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));
        return equipo.getUsuarios().contains(usuario);
    }

    @Transactional(readOnly = true)
    public RolEquipo rolEnEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));
        return equipo.getRol(usuario);
    }

    @Transactional
    public void cambiarRolEquipo(Long idEquipo, Long idUsuario,
                                 RolEquipo nuevoRol, Long idUsuarioAccion) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));

        if (!puedeGestionarEquipo(idEquipo, idUsuarioAccion)) {
            throw new EquipoServiceException("No tienes permisos para cambiar roles");
        }

        if (!equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario no pertenece al equipo");
        }

        if (equipo.getCreador() != null
                && equipo.getCreador().getId().equals(idUsuario)
                && nuevoRol == RolEquipo.MIEMBRO) {
            throw new EquipoServiceException("El creador no puede dejar de ser administrador");
        }

        if (nuevoRol == RolEquipo.MIEMBRO
                && equipo.getRol(usuario) == RolEquipo.ADMIN
                && equipo.getAdministradores().size() <= 1) {
            throw new EquipoServiceException("Debe haber al menos un administrador");
        }

        equipo.addUsuario(usuario, nuevoRol);
        equipoRepository.save(equipo);
    }

    @Transactional(readOnly = true)
    public Map<Long, String> rolesEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));

        Map<Long, String> roles = new HashMap<>();
        for (EquipoUsuario membresia : equipo.getMembresias()) {
            roles.put(membresia.getUsuario().getId(), membresia.getRol().name());
        }
        return roles;
    }

    private EquipoData toEquipoData(Equipo equipo) {
        EquipoData data = modelMapper.map(equipo, EquipoData.class);

        if (equipo.getCreador() != null) {
            data.setCreadorId(equipo.getCreador().getId());
            data.setCreadorNombre(equipo.getCreador().getNombre() != null
                    ? equipo.getCreador().getNombre()
                    : equipo.getCreador().getEmail());
        }

        data.setNumeroMiembros(equipo.getUsuarios().size());

        data.setAdministradorIds(equipo.getAdministradores().stream()
                .map(Usuario::getId)
                .collect(Collectors.toList()));

        return data;
    }

    @Transactional(readOnly = true)
    public EquipoData recuperarEquipo(Long id) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));
        return toEquipoData(equipo);
    }

    @Transactional(readOnly = true)
    public List<EquipoData> findAllOrdenadoPorNombre() {
        List<EquipoData> equiposData = new ArrayList<>();

        for (Equipo equipo : equipoRepository.findAll()) {
            equiposData.add(toEquipoData(equipo));
        }
        equiposData.sort(Comparator.comparing(EquipoData::getNombre));
        return equiposData;
    }

    @Transactional
    public void añadirUsuarioAEquipo(Long id, Long id1) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));
        Usuario usuario = usuarioRepository.findById(id1)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + id1));

        if (equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario ya pertenece al equipo");
        }
        equipo.addUsuario(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioData> usuariosEquipo(Long id) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));

        return equipo.getUsuarios().stream()
                .map(usuario -> modelMapper.map(usuario, UsuarioData.class))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EquipoData> equiposUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + id));

        List<EquipoData> equiposData = new ArrayList<>();
        for (Equipo equipo : usuario.getEquipos()) {
            equiposData.add(toEquipoData(equipo));
        }
        equiposData.sort(Comparator.comparing(EquipoData::getNombre));

        return equiposData;
    }

    @Transactional(readOnly = true)
    public List<UsuarioData> companerosDeEquipo(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuario));

        Map<Long, UsuarioData> companeros = new LinkedHashMap<>();
        for (Equipo equipo : usuario.getEquipos()) {
            for (Usuario miembro : equipo.getUsuarios()) {
                if (miembro.getId() == null || Objects.equals(miembro.getId(), idUsuario)) {
                    continue;
                }
                companeros.putIfAbsent(miembro.getId(), modelMapper.map(miembro, UsuarioData.class));
            }
        }

        return companeros.values().stream()
                .sorted(Comparator.comparing((UsuarioData u) -> (u.getNombre() == null ? "" : u.getNombre()).toLowerCase(Locale.ROOT))
                        .thenComparing((UsuarioData u) -> (u.getEmail() == null ? "" : u.getEmail().toLowerCase(Locale.ROOT))))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public boolean compartenEquipo(Long idUsuarioA, Long idUsuarioB) {
        if (idUsuarioA == null || idUsuarioB == null || Objects.equals(idUsuarioA, idUsuarioB)) {
            return false;
        }
        Usuario usuarioA = usuarioRepository.findById(idUsuarioA)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuarioA));
        Usuario usuarioB = usuarioRepository.findById(idUsuarioB)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuarioB));

        for (Equipo equipo : usuarioA.getEquipos()) {
            if (usuarioB.getEquipos().contains(equipo)) {
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void eliminarUsuarioDeEquipo(Long id, Long id1) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));
        Usuario usuario = usuarioRepository.findById(id1)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + id1));

        if (!equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario no pertenece al equipo");
        }
        if (equipo.getRol(usuario) == RolEquipo.ADMIN
                && equipo.getAdministradores().size() <= 1) {
            throw new EquipoServiceException("El último administrador no puede salir");
        }
        if (equipo.getCreador() != null && equipo.getCreador().getId().equals(id1)) {
            equipo.setCreador(null);
        }

        liberarTareasDeMiembro(id, id1);
        equipo.removeUsuario(usuario);
        equipoRepository.save(equipo);
    }

    @Transactional
    public EquipoData renombrarEquipo(Long id, String nuevoNombre) {
        return renombrarEquipo(id, nuevoNombre, null, false);
    }

    @Transactional
    public EquipoData renombrarEquipo(Long id, String nuevoNombre,
                                      MultipartFile archivoImagen, boolean eliminarImagen) {

        if (nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            throw new EquipoServiceException("El equipo no tiene nombre");
        }

        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));

        String nombre = nuevoNombre.trim();

        boolean existe = equipoRepository.findAll().stream()
                .anyMatch(e -> !e.getId().equals(id)
                        && e.getNombre().equalsIgnoreCase(nombre));

        if (existe) {
            throw new EquipoServiceException("Ya existe un equipo con el nombre " + nombre);
        }

        String imagenAnterior = equipo.getImagen();
        String imagenNueva = imagenAnterior;

        try {
            if (archivoImagen != null && !archivoImagen.isEmpty()) {
                imagenNueva = almacenImagenesService.guardar(archivoImagen);
            } else if (eliminarImagen) {
                imagenNueva = null;
            }
        } catch (ImagenServiceException e) {
            throw new EquipoServiceException(e.getMessage());
        }

        equipo.setNombre(nombre);
        equipo.setImagen(imagenNueva);

        try {
            equipo = equipoRepository.save(equipo);
        } catch (RuntimeException e) {
            if (!Objects.equals(imagenAnterior, imagenNueva)) {
                almacenImagenesService.eliminar(imagenNueva);
            }
            throw e;
        }

        if (!Objects.equals(imagenAnterior, imagenNueva)) {
            almacenImagenesService.eliminar(imagenAnterior);
        }

        return toEquipoData(equipo);
    }

    @Transactional
    public void eliminarEquipo(Long id) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + id));

        String imagen = equipo.getImagen();

        for (Usuario usuario : new HashSet<>(equipo.getUsuarios())) {
            equipo.removeUsuario(usuario);
        }

        for (Tarea tarea : tareaRepository.findByEquipoIdOrderByFechaCreacionDesc(id)) {
            for (Subtarea subtarea : subtareaRepository.findByTareaOrderByIdAsc(tarea)) {
                subtareaRepository.delete(subtarea);
            }
            tareaRepository.delete(tarea);
        }

        equipoRepository.delete(equipo);

        almacenImagenesService.eliminar(imagen);
    }

    @Transactional
    public void expulsarUsuarioDeEquipo(Long idEquipo, Long idUsuarioExpulsado, Long idUsuarioAccion) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("No existe el equipo con id " + idEquipo));

        Usuario expulsado = usuarioRepository.findById(idUsuarioExpulsado)
                .orElseThrow(() -> new EquipoServiceException("No existe el usuario con id " + idUsuarioExpulsado));

        if (equipo.getCreador() != null && equipo.getCreador().getId().equals(idUsuarioExpulsado)) {
            throw new EquipoServiceException("No se puede expulsar al creador del equipo");
        }

        if (equipo.getRol(expulsado) == RolEquipo.ADMIN
                && equipo.getAdministradores().size() <= 1) {
            throw new EquipoServiceException("No se puede expulsar al último administrador");
        }

        if (!puedeGestionarEquipo(idEquipo, idUsuarioAccion)) {
            throw new EquipoServiceException("No tienes permisos para expulsar miembros");
        }

        if (!equipo.getUsuarios().contains(expulsado)) {
            throw new EquipoServiceException("El usuario no pertenece al equipo");
        }

        liberarTareasDeMiembro(idEquipo, idUsuarioExpulsado);
        equipo.removeUsuario(expulsado);
        equipoRepository.save(equipo);
    }

    private void liberarTareasDeMiembro(Long idEquipo, Long idUsuario) {
        for (Tarea tarea : tareaRepository.findByEquipoIdAndUsuarioId(idEquipo, idUsuario)) {
            tarea.reasignarA(null);
            tarea.setFechaUltimaModificacion(new Date());
            tareaRepository.save(tarea);
        }
    }
}
