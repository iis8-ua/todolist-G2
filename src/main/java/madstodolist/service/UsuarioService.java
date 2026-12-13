package madstodolist.service;

import madstodolist.dto.UsuarioData;
import madstodolist.model.Usuario;
import madstodolist.model.VerificacionCuenta;
import madstodolist.repository.UsuarioRepository;
import madstodolist.repository.VerificacionCuentaRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalTime;
import java.util.Objects;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService {

    Logger logger = LoggerFactory.getLogger(UsuarioService.class);

    public enum LoginStatus {LOGIN_OK, USER_NOT_FOUND, ERROR_PASSWORD, USER_BLOCKED, USER_NOT_CONFIRMED}

    public enum ConfirmStatus {OK, INVALID, EXPIRED, ALREADY_USED, ALREADY_CONFIRMED}

    public static class ConfirmResult {
        private final ConfirmStatus status;
        private final String email;

        public ConfirmResult(ConfirmStatus status, String email) {
            this.status = status;
            this.email = email;
        }

        public ConfirmStatus getStatus() {
            return status;
        }

        public String getEmail() {
            return email;
        }
    }

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private VerificacionCuentaRepository verificacionCuentaRepository;
    @Autowired
    private EmailService emailService;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private AlmacenImagenesService almacenImagenesService;

    @Value("${app.confirmacion.expiracion-horas:24}")
    private long horasExpiracionConfirmacion;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Transactional(readOnly = true)
    public LoginStatus login(String eMail, String password) {
        Optional<Usuario> usuario = usuarioRepository.findByEmail(eMail);
        if (!usuario.isPresent()) {
            return LoginStatus.USER_NOT_FOUND;
        } else if (usuario.get().getPassword() == null || !usuario.get().getPassword().equals(password)) {
            return LoginStatus.ERROR_PASSWORD;
        } else if (usuario.get().isBloqueado()) {
            return LoginStatus.USER_BLOCKED;
        } else if (!usuario.get().isConfirmado()) {
            return LoginStatus.USER_NOT_CONFIRMED;
        } else {
            return LoginStatus.LOGIN_OK;
        }
    }

    @Transactional
    public void cambiaPassword(Long idUsuario, String actual, String nueva) {
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new UsuarioServiceException("No existe el usuario con id " + idUsuario);
        }
        if (!usuario.getPassword().equals(actual)) {
            throw new UsuarioServiceException("La contraseña actual no es correcta");
        }
        if (nueva == null || nueva.trim().isEmpty()) {
            throw new UsuarioServiceException("La nueva contraseña no puede estar vacía");
        }
        if (nueva.length() < 6) {
            throw new UsuarioServiceException("La nueva contraseña debe tener al menos 6 caracteres");
        }
        if (nueva.equals(actual)) {
            throw new UsuarioServiceException("La nueva contraseña debe ser distinta de la actual");
        }
        usuario.setPassword(nueva);
        usuarioRepository.save(usuario);
    }

    // Se añade un usuario en la aplicación.
    // El email y password del usuario deben ser distinto de null
    // El email no debe estar registrado en la base de datos
    @Transactional
    public UsuarioData registrar(UsuarioData usuario) {
        Optional<Usuario> usuarioBD = usuarioRepository.findByEmail(usuario.getEmail());
        if (usuarioBD.isPresent())
            throw new UsuarioServiceException("El usuario " + usuario.getEmail() + " ya está registrado");
        else if (usuario.getEmail() == null)
            throw new UsuarioServiceException("El usuario no tiene email");
        else if (usuario.getPassword() == null)
            throw new UsuarioServiceException("El usuario no tiene password");
        else if (usuario.isAdministrador() && usuarioRepository.existsByAdministradorTrue())
            throw new UsuarioServiceException("Ya existe un usuario administrador");
        else {
            Usuario usuarioNuevo = modelMapper.map(usuario, Usuario.class);
            usuarioNuevo.setConfirmado(false);
            usuarioNuevo = usuarioRepository.save(usuarioNuevo);
            crearYEnviarConfirmacion(usuarioNuevo);
            return modelMapper.map(usuarioNuevo, UsuarioData.class);
        }
    }

    @Transactional
    public ConfirmResult confirmarCuenta(String token) {
        if (token == null || token.trim().isEmpty()) {
            return new ConfirmResult(ConfirmStatus.INVALID, null);
        }

        VerificacionCuenta verificacion = verificacionCuentaRepository.findByToken(token).orElse(null);
        if (verificacion == null) {
            return new ConfirmResult(ConfirmStatus.INVALID, null);
        }

        Usuario usuario = verificacion.getUsuario();
        String email = usuario != null ? usuario.getEmail() : null;

        if (verificacion.isUsado()) {
            return new ConfirmResult(ConfirmStatus.ALREADY_USED, email);
        }

        Date ahora = new Date();
        if (verificacion.haCaducado(ahora)) {
            verificacion.setUsado(true);
            verificacionCuentaRepository.save(verificacion);
            return new ConfirmResult(ConfirmStatus.EXPIRED, email);
        }

        verificacion.setUsado(true);
        verificacionCuentaRepository.save(verificacion);

        if (usuario != null) {
            if (usuario.isConfirmado()) {
                return new ConfirmResult(ConfirmStatus.ALREADY_CONFIRMED, email);
            }
            usuario.setConfirmado(true);
            usuarioRepository.save(usuario);
        }
        return new ConfirmResult(ConfirmStatus.OK, email);
    }

    @Transactional
    public void reenviarConfirmacion(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new UsuarioServiceException("Introduce un correo electrónico");
        }
        String normalizado = email.trim();
        Usuario usuario = usuarioRepository.findByEmail(normalizado).orElse(null);
        if (usuario == null) {
            throw new UsuarioServiceException("No existe ninguna cuenta con ese correo");
        }
        if (usuario.isConfirmado()) {
            throw new UsuarioServiceException("La cuenta ya está confirmada. Ya puedes iniciar sesión.");
        }

        for (VerificacionCuenta verificacion : verificacionCuentaRepository.findAll()) {
            if (verificacion.getUsuario() != null
                    && usuario.getId().equals(verificacion.getUsuario().getId())
                    && !verificacion.isUsado()) {
                verificacion.setUsado(true);
                verificacionCuentaRepository.save(verificacion);
            }
        }

        crearYEnviarConfirmacion(usuario);
    }

    private void crearYEnviarConfirmacion(Usuario usuario) {
        String token = UUID.randomUUID().toString();
        Date expiracion = new Date(System.currentTimeMillis() + horasExpiracionConfirmacion * 60L * 60L * 1000L);
        VerificacionCuenta verificacion = new VerificacionCuenta(token, usuario, expiracion);
        verificacionCuentaRepository.save(verificacion);

        String enlace = baseUrl + "/confirmar?token=" + token;
        emailService.enviarConfirmacion(usuario.getEmail(), enlace);
    }

    @Transactional
    public UsuarioData actualizarHorario(Long idUsuario, LocalTime horaInicio, LocalTime horaFin) {
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new UsuarioServiceException("No existe el usuario con id " + idUsuario);
        }
        if (horaInicio == null || horaFin == null || !horaInicio.isBefore(horaFin)) {
            throw new UsuarioServiceException("La hora de inicio debe ser anterior a la hora de fin");
        }
        usuario.setHoraInicioJornada(horaInicio);
        usuario.setHoraFinJornada(horaFin);
        usuario = usuarioRepository.save(usuario);
        return modelMapper.map(usuario, UsuarioData.class);
    }

    @Transactional
    public UsuarioData actualizarPerfil(Long idUsuario, String email, String nombre, Date fechaNacimiento) {
        return actualizarPerfil(idUsuario, email, nombre, fechaNacimiento, null, false);
    }

    @Transactional
    public UsuarioData actualizarPerfil(Long idUsuario, String email, String nombre, Date fechaNacimiento,
                                        MultipartFile archivoImagen, boolean eliminarImagen) {

        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);

        if (usuario == null) {
            throw new UsuarioServiceException("No existe el usuario con id " + idUsuario);
        }

        if (email == null || email.trim().isEmpty()) {
            throw new UsuarioServiceException("El correo electrónico no puede estar vacío");
        }

        String emailNormalizado = email.trim();
        Usuario usuarioConEmail = usuarioRepository.findByEmail(emailNormalizado).orElse(null);

        if (usuarioConEmail != null && !usuarioConEmail.getId().equals(idUsuario)) {
            throw new UsuarioServiceException("El correo " + emailNormalizado + " ya está registrado");
        }

        String imagenAnterior = usuario.getImagen();
        String imagenNueva = imagenAnterior;

        try {
            if (archivoImagen != null && !archivoImagen.isEmpty()) {
                imagenNueva = almacenImagenesService.guardar(archivoImagen);
            } else if (eliminarImagen) {
                imagenNueva = null;
            }
        } catch (ImagenServiceException e) {
            throw new UsuarioServiceException(e.getMessage());
        }

        usuario.setEmail(emailNormalizado);
        usuario.setNombre(nombre);
        usuario.setFechaNacimiento(fechaNacimiento);
        usuario.setImagen(imagenNueva);

        try {
            usuario = usuarioRepository.save(usuario);
        } catch (RuntimeException e) {
            if (!Objects.equals(imagenAnterior, imagenNueva)) {
                almacenImagenesService.eliminar(imagenNueva);
            }
            throw e;
        }

        if (!Objects.equals(imagenAnterior, imagenNueva)) {
            almacenImagenesService.eliminar(imagenAnterior);
        }

        return modelMapper.map(usuario, UsuarioData.class);
    }

    @Transactional(readOnly = true)
    public UsuarioData findByEmail(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null) return null;
        else {
            return modelMapper.map(usuario, UsuarioData.class);
        }
    }

    @Transactional(readOnly = true)
    public UsuarioData findById(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) return null;
        else {
            return modelMapper.map(usuario, UsuarioData.class);
        }
    }

    @Transactional(readOnly=true)
    public List<UsuarioData> todosUsuarios() {
        List<UsuarioData> usuarios = new ArrayList<>();

        for (Usuario usuario : usuarioRepository.findAll()) {
            usuarios.add(modelMapper.map(usuario, UsuarioData.class));
        }

        return usuarios;
    }

    @Transactional(readOnly = true)
    public boolean existeAdministrador() {
        return usuarioRepository.existsByAdministradorTrue();
    }

    @Transactional(readOnly = true)
    public boolean esAdministrador(Long usuarioId) {
        return usuarioRepository.existsByIdAndAdministradorTrue(usuarioId);
    }

    @Transactional
    public void cambiarEstadoBloqueo(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);

        if (usuario != null) {
            usuario.setBloqueado(!usuario.isBloqueado());
        }
    }
}
