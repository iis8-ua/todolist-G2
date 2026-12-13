package madstodolist.service;

import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalTime;
import java.util.List;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private madstodolist.repository.UsuarioRepository usuarioRepository;

    @Autowired
    private madstodolist.repository.VerificacionCuentaRepository verificacionCuentaRepository;

    // Método para inicializar los datos de prueba en la BD
    // Devuelve el identificador del usuario de la BD
    Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");
        usuario.setPassword("123");
        UsuarioData nuevoUsuario = usuarioService.registrar(usuario);
        confirmarUsuario(nuevoUsuario.getId());
        return nuevoUsuario.getId();
    }

    private void confirmarUsuario(Long usuarioId) {
        madstodolist.model.Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario != null) {
            usuario.setConfirmado(true);
            usuarioRepository.save(usuario);
        }
    }

    @Test
    public void servicioLoginUsuario() {
        // GIVEN
        // Un usuario en la BD

        addUsuarioBD();

        // WHEN
        // intentamos logear un usuario y contraseña correctos
        UsuarioService.LoginStatus loginStatus1 = usuarioService.login("user@ua", "123");

        // intentamos logear un usuario correcto, con una contraseña incorrecta
        UsuarioService.LoginStatus loginStatus2 = usuarioService.login("user@ua", "000");

        // intentamos logear un usuario que no existe,
        UsuarioService.LoginStatus loginStatus3 = usuarioService.login("pepito.perez@gmail.com", "12345678");

        // THEN

        // el valor devuelto por el primer login es LOGIN_OK,
        assertThat(loginStatus1).isEqualTo(UsuarioService.LoginStatus.LOGIN_OK);

        // el valor devuelto por el segundo login es ERROR_PASSWORD,
        assertThat(loginStatus2).isEqualTo(UsuarioService.LoginStatus.ERROR_PASSWORD);

        // y el valor devuelto por el tercer login es USER_NOT_FOUND.
        assertThat(loginStatus3).isEqualTo(UsuarioService.LoginStatus.USER_NOT_FOUND);
    }

    @Test
    public void servicioRegistroUsuario() {
        // WHEN
        // Registramos un usuario con un e-mail no existente en la base de datos,

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("usuario.prueba2@gmail.com");
        usuario.setPassword("12345678");

        usuarioService.registrar(usuario);

        // THEN
        // el usuario se añade correctamente al sistema.

        UsuarioData usuarioBaseDatos = usuarioService.findByEmail("usuario.prueba2@gmail.com");
        assertThat(usuarioBaseDatos).isNotNull();
        assertThat(usuarioBaseDatos.getEmail()).isEqualTo("usuario.prueba2@gmail.com");
        assertThat(usuarioBaseDatos.isConfirmado()).isFalse();
    }

    @Test
    public void servicioRegistroUsuarioExcepcionConNullPassword() {
        // WHEN, THEN
        // Si intentamos registrar un usuario con un password null,
        // se produce una excepción de tipo UsuarioServiceException

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("usuario.prueba@gmail.com");

        Assertions.assertThrows(UsuarioServiceException.class, () -> {
            usuarioService.registrar(usuario);
        });
    }


    @Test
    public void servicioRegistroUsuarioExcepcionConEmailRepetido() {
        // GIVEN
        // Un usuario en la BD

        addUsuarioBD();

        // THEN
        // Si registramos un usuario con un e-mail ya existente en la base de datos,
        // , se produce una excepción de tipo UsuarioServiceException

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("12345678");

        Assertions.assertThrows(UsuarioServiceException.class, () -> {
            usuarioService.registrar(usuario);
        });
    }

    @Test
    public void servicioRegistroUsuarioDevuelveUsuarioConId() {

        // WHEN
        // Si registramos en el sistema un usuario con un e-mail no existente en la base de datos,
        // y un password no nulo,

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("usuario.prueba@gmail.com");
        usuario.setPassword("12345678");

        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);

        // THEN
        // se actualiza el identificador del usuario

        assertThat(usuarioNuevo.getId()).isNotNull();

        // con el identificador que se ha guardado en la BD.

        UsuarioData usuarioBD = usuarioService.findById(usuarioNuevo.getId());
        assertThat(usuarioBD).isEqualTo(usuarioNuevo);
        assertThat(usuarioBD.isConfirmado()).isFalse();
    }

    @Test
    public void servicioLoginUsuarioNoConfirmado() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("noconfirmado@ua");
        usuario.setPassword("123");
        usuarioService.registrar(usuario);

        UsuarioService.LoginStatus loginStatus = usuarioService.login("noconfirmado@ua", "123");

        assertThat(loginStatus).isEqualTo(UsuarioService.LoginStatus.USER_NOT_CONFIRMED);
    }

    @Test
    public void confirmarCuentaActivaUsuarioYPermiteLogin() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("confirmar@ua");
        usuario.setPassword("123");
        UsuarioData registrado = usuarioService.registrar(usuario);

        java.util.List<madstodolist.model.VerificacionCuenta> verificaciones = new java.util.ArrayList<>();
        for (madstodolist.model.VerificacionCuenta v : verificacionCuentaRepository.findAll()) verificaciones.add(v);
        madstodolist.model.VerificacionCuenta verificacion = verificaciones.get(0);

        UsuarioService.ConfirmResult resultado = usuarioService.confirmarCuenta(verificacion.getToken());

        assertThat(resultado.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.OK);
        assertThat(usuarioService.findById(registrado.getId()).isConfirmado()).isTrue();
        assertThat(usuarioService.login("confirmar@ua", "123")).isEqualTo(UsuarioService.LoginStatus.LOGIN_OK);
    }

    @Test
    public void confirmarCuentaConTokenInvalidoOCaducadoOYaUsado() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("caduca@ua");
        usuario.setPassword("123");
        UsuarioData registrado = usuarioService.registrar(usuario);

        java.util.List<madstodolist.model.VerificacionCuenta> verificaciones = new java.util.ArrayList<>();
        for (madstodolist.model.VerificacionCuenta v : verificacionCuentaRepository.findAll()) verificaciones.add(v);
        madstodolist.model.VerificacionCuenta verificacion = verificaciones.get(0);

        // caducado
        verificacion.setFechaExpiracion(new java.util.Date(System.currentTimeMillis() - 1000));
        verificacionCuentaRepository.save(verificacion);
        UsuarioService.ConfirmResult caducado = usuarioService.confirmarCuenta(verificacion.getToken());
        assertThat(caducado.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.EXPIRED);
        assertThat(usuarioService.findById(registrado.getId()).isConfirmado()).isFalse();

        // reenviar genera nuevo token y el antiguo ya usado no confirma
        usuarioService.reenviarConfirmacion("caduca@ua");
        UsuarioService.ConfirmResult usado = usuarioService.confirmarCuenta(verificacion.getToken());
        assertThat(usado.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.ALREADY_USED);

        java.util.List<madstodolist.model.VerificacionCuenta> nuevas = new java.util.ArrayList<>();
        for (madstodolist.model.VerificacionCuenta v : verificacionCuentaRepository.findAll()) nuevas.add(v);
        madstodolist.model.VerificacionCuenta nueva = null;
        for (madstodolist.model.VerificacionCuenta v : nuevas) {
            if (!v.isUsado()) { nueva = v; break; }
        }
        assertThat(nueva).isNotNull();
        UsuarioService.ConfirmResult ok = usuarioService.confirmarCuenta(nueva.getToken());
        assertThat(ok.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.OK);

        UsuarioService.ConfirmResult otraVez = usuarioService.confirmarCuenta(nueva.getToken());
        assertThat(otraVez.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.ALREADY_USED);

        UsuarioService.ConfirmResult invalido = usuarioService.confirmarCuenta("no-existe");
        assertThat(invalido.getStatus()).isEqualTo(UsuarioService.ConfirmStatus.INVALID);
    }

    @Test
    public void servicioConsultaUsuarioDevuelveUsuario() {
        // GIVEN
        // Un usuario en la BD

        Long usuarioId = addUsuarioBD();

        // WHEN
        // recuperamos un usuario usando su e-mail,

        UsuarioData usuario = usuarioService.findByEmail("user@ua");

        // THEN
        // el usuario obtenido es el correcto.

        assertThat(usuario.getId()).isEqualTo(usuarioId);
        assertThat(usuario.getEmail()).isEqualTo("user@ua");
        assertThat(usuario.getNombre()).isEqualTo("Usuario Ejemplo");
    }

    @Test
    public void servicioConsultaTodosLosUsuarios() {
        //arrange
        addUsuarioBD();

        UsuarioData usuario2 = new UsuarioData();
        usuario2.setEmail("user2@ua");
        usuario2.setNombre("Segundo Usuario");
        usuario2.setPassword("123");
        usuarioService.registrar(usuario2);

        //act
        List<UsuarioData> usuarios = usuarioService.todosUsuarios();

        //assert
        assertThat(usuarios).hasSize(2);
        assertThat(usuarios).extracting(UsuarioData::getEmail)
                .containsExactlyInAnyOrder("user@ua", "user2@ua");
    }

    @Test
    public void servicioConsultaUsuarioNoExistenteDevuelveNull() {
        //arrange y act
        UsuarioData usuario = usuarioService.findById(999L);

        //assert
        assertThat(usuario).isNull();
    }

    @Test
    public void servicioRegistraUsuarioAdministrador() {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("admin@ua");
        usuario.setNombre("Administrador");
        usuario.setPassword("123");
        usuario.setAdministrador(true);

        //act
        UsuarioData registrado = usuarioService.registrar(usuario);

        //assert
        assertThat(registrado).isNotNull();
        assertThat(registrado.isAdministrador()).isTrue();
    }

    @Test
    public void servicioNoPermiteDosAdministradores() {
        //arrange
        UsuarioData admin1 = new UsuarioData();
        admin1.setEmail("admin1@ua");
        admin1.setNombre("Admin 1");
        admin1.setPassword("123");
        admin1.setAdministrador(true);

        //act
        usuarioService.registrar(admin1);

        UsuarioData admin2 = new UsuarioData();
        admin2.setEmail("admin2@ua");
        admin2.setNombre("Admin 2");
        admin2.setPassword("123");
        admin2.setAdministrador(true);

        //assert
        assertThatThrownBy(() -> usuarioService.registrar(admin2)).isInstanceOf(UsuarioServiceException.class);
    }

    @Test
    public void servicioCompruebaSiUsuarioEsAdministrador() {
        //arrange
        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setNombre("Administrador");
        admin.setPassword("1234");
        admin.setAdministrador(true);

        //act
        UsuarioData registrado = usuarioService.registrar(admin);

        //assert
        assertThat(usuarioService.esAdministrador(registrado.getId())).isTrue();
    }

    @Test
    public void servicioCompruebaSiUsuarioNoEsAdministrador() {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");
        usuario.setPassword("1234");
        usuario.setAdministrador(false);

        //act
        UsuarioData registrado = usuarioService.registrar(usuario);

        //assert
        assertThat(usuarioService.esAdministrador(registrado.getId())).isFalse();
    }

    @Test
    public void servicioBloqueaUsuario() {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("1234");
        usuario.setBloqueado(false);

        UsuarioData registrado = usuarioService.registrar(usuario);

        //act
        usuarioService.cambiarEstadoBloqueo(registrado.getId());

        UsuarioData bloqueado = usuarioService.findById(registrado.getId());

        //assert
        assertThat(bloqueado.isBloqueado()).isTrue();
    }

    @Test
    public void servicioHabilitaUsuario() {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");
        usuario.setPassword("1234");
        usuario.setBloqueado(true);

        UsuarioData registrado = usuarioService.registrar(usuario);

        //act
        usuarioService.cambiarEstadoBloqueo(registrado.getId());

        UsuarioData habilitado = usuarioService.findById(registrado.getId());

        //assert
        assertThat(habilitado).isNotNull();
        assertThat(habilitado.isBloqueado()).isFalse();
    }

    @Test
    public void actualizarPerfilGuardaCambios() {
        Long id = addUsuarioBD();
        Date fecha = java.sql.Date.valueOf("1995-06-20");

        UsuarioData actualizado = usuarioService.actualizarPerfil(id, "nuevo@ua", "Nuevo Nombre", fecha);

        assertThat(actualizado.getEmail()).isEqualTo("nuevo@ua");
        assertThat(actualizado.getNombre()).isEqualTo("Nuevo Nombre");
        assertThat(actualizado.getFechaNacimiento()).isEqualTo(fecha);

        UsuarioData usuarioBD = usuarioService.findById(id);
        assertThat(usuarioBD.getEmail()).isEqualTo("nuevo@ua");
        assertThat(usuarioBD.getNombre()).isEqualTo("Nuevo Nombre");
        assertThat(usuarioBD.getFechaNacimiento()).isEqualTo(fecha);
    }

    @Test
    public void actualizarPerfilNoModificaPasswordRolNiBloqueo() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");
        usuario.setPassword("123");
        usuario.setAdministrador(true);
        usuario.setBloqueado(true);

        UsuarioData registrado = usuarioService.registrar(usuario);

        usuarioService.actualizarPerfil(registrado.getId(), "nuevo@ua", "Nuevo", null);

        UsuarioData actualizado = usuarioService.findById(registrado.getId());
        assertThat(actualizado.getPassword()).isEqualTo("123");
        assertThat(actualizado.isAdministrador()).isTrue();
        assertThat(actualizado.isBloqueado()).isTrue();
    }

    @Test
    public void actualizarPerfilConEmailDeOtroUsuarioLanzaExcepcion() {
        Long id1 = addUsuarioBD();

        UsuarioData usuario2 = new UsuarioData();
        usuario2.setEmail("otro@ua");
        usuario2.setPassword("123");
        usuarioService.registrar(usuario2);

        assertThatThrownBy(() -> usuarioService.actualizarPerfil(id1, "otro@ua", "Nombre", null)).isInstanceOf(UsuarioServiceException.class);

        UsuarioData usuario1BD = usuarioService.findById(id1);
        assertThat(usuario1BD.getEmail()).isEqualTo("user@ua");
    }

    @Test
    public void cambiaPasswordCorrectamente() {
        Long id = addUsuarioBD();

        usuarioService.cambiaPassword(id, "123", "nueva123");

        assertThat(usuarioService.login("user@ua", "nueva123"))
                .isEqualTo(UsuarioService.LoginStatus.LOGIN_OK);
        assertThat(usuarioService.login("user@ua", "123"))
                .isEqualTo(UsuarioService.LoginStatus.ERROR_PASSWORD);
    }

    @Test
    public void cambiaPasswordConActualIncorrectaLanzaExcepcion() {
        Long id = addUsuarioBD();

        assertThatThrownBy(() -> usuarioService.cambiaPassword(id, "incorrecta", "nueva123"))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("actual");

        assertThat(usuarioService.login("user@ua", "123"))
                .isEqualTo(UsuarioService.LoginStatus.LOGIN_OK);
    }

    @Test
    public void cambiaPasswordConNuevaVaciaLanzaExcepcion() {
        Long id = addUsuarioBD();

        assertThatThrownBy(() -> usuarioService.cambiaPassword(id, "123", "   "))
                .isInstanceOf(UsuarioServiceException.class);
    }

    @Test
    public void cambiaPasswordConNuevaCortaLanzaExcepcion() {
        Long id = addUsuarioBD();

        assertThatThrownBy(() -> usuarioService.cambiaPassword(id, "123", "12345"))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("6");
    }

    @Test
    public void cambiaPasswordIgualALaActualLanzaExcepcion() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user6@ua");
        usuario.setPassword("123456");
        Long id = usuarioService.registrar(usuario).getId();

        assertThatThrownBy(() -> usuarioService.cambiaPassword(id, "123456", "123456"))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("distinta");
    }

    @Test
    public void cambiaPasswordDeUsuarioInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> usuarioService.cambiaPassword(999L, "123", "nueva123"))
                .isInstanceOf(UsuarioServiceException.class);
    }

    @Test
    public void actualizarHorarioGuardaLaJornadaDelUsuario() {
        Long id = addUsuarioBD();

        usuarioService.actualizarHorario(id, LocalTime.of(8, 0), LocalTime.of(22, 0));

        UsuarioData usuario = usuarioService.findById(id);
        assertThat(usuario.getHoraInicioJornada()).isEqualTo(LocalTime.of(8, 0));
        assertThat(usuario.getHoraFinJornada()).isEqualTo(LocalTime.of(22, 0));
    }
}
