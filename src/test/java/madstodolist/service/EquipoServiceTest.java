package madstodolist.service;

import madstodolist.dto.UsuarioData;
import madstodolist.model.RolEquipo;
import madstodolist.model.Usuario;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import madstodolist.dto.EquipoData;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EquipoServiceTest {

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Test
    public void crearRecuperarEquipo() {
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThat(equipo.getId()).isNotNull();

        EquipoData equipoBd = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBd).isNotNull();
        assertThat(equipoBd.getNombre()).isEqualTo("Proyecto 1");
    }

    @Test
    public void listadoEquiposOrdenAlfabetico() {
        // GIVEN
        // Dos equipos en la base de datos
        equipoService.crearEquipo("Proyecto BBB");
        equipoService.crearEquipo("Proyecto AAA");

        // WHEN
        // Recuperamos los equipos
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();

        // THEN
        // Los equipos están ordenados por nombre
        assertThat(equipos).hasSize(2);
        assertThat(equipos.get(0).getNombre()).isEqualTo("Proyecto AAA");
        assertThat(equipos.get(1).getNombre()).isEqualTo("Proyecto BBB");
    }

    @Test
    public void añadirUsuarioAEquipo() {
        // GIVEN
        // Un usuario y un equipo en la base de datos
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");

        // WHEN
        // Añadimos el usuario al equipo
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // THEN
        // El usuario pertenece al equipo
        List<UsuarioData> usuarios = equipoService.usuariosEquipo(equipo.getId());
        assertThat(usuarios).hasSize(1);
        assertThat(usuarios.get(0).getEmail()).isEqualTo("user@ua");
    }

    @Test
    public void recuperarEquiposDeUsuario() {
        // GIVEN
        // Un usuario y dos equipos en la base de datos
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);
        EquipoData equipo1 = equipoService.crearEquipo("Proyecto 1");
        EquipoData equipo2 = equipoService.crearEquipo("Proyecto 2");
        equipoService.añadirUsuarioAEquipo(equipo1.getId(), usuario.getId());
        equipoService.añadirUsuarioAEquipo(equipo2.getId(), usuario.getId());

        // WHEN
        // Recuperamos los equipos del usuario
        List<EquipoData> equipos = equipoService.equiposUsuario(usuario.getId());

        // THEN
        // El usuario pertenece a los dos equipos
        assertThat(equipos).hasSize(2);
        assertThat(equipos.get(0).getNombre()).isEqualTo("Proyecto 1");
        assertThat(equipos.get(1).getNombre()).isEqualTo("Proyecto 2");
    }

    @Test
    public void comprobarExcepciones() {
        // Comprobamos las excepciones lanzadas por los métodos
        // recuperarEquipo, añadirUsuarioAEquipo, usuariosEquipo y equiposUsuario
        assertThatThrownBy(() -> equipoService.recuperarEquipo(1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.añadirUsuarioAEquipo(1L, 1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.usuariosEquipo(1L))
                .isInstanceOf(EquipoServiceException.class);
        assertThatThrownBy(() -> equipoService.equiposUsuario(1L))
                .isInstanceOf(EquipoServiceException.class);

        // Creamos un equipo pero no un usuario y comprobamos que también se lanza una excepción
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        assertThatThrownBy(() -> equipoService.añadirUsuarioAEquipo(equipo.getId(), 1L))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void eliminarUsuarioDeEquipo() {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // WHEN
        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), usuario.getId());

        // THEN
        List<UsuarioData> usuarios = equipoService.usuariosEquipo(equipo.getId());
        assertThat(usuarios).isEmpty();

        List<EquipoData> equipos = equipoService.equiposUsuario(usuario.getId());
        assertThat(equipos).isEmpty();
    }

    @Test
    public void renombrarEquipo() {
        // GIVEN
        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");

        // WHEN
        EquipoData renombrado = equipoService.renombrarEquipo(equipo.getId(), "Proyecto 2");

        // THEN
        assertThat(renombrado.getId()).isEqualTo(equipo.getId());
        assertThat(renombrado.getNombre()).isEqualTo("Proyecto 2");
        assertThat(equipoService.recuperarEquipo(equipo.getId()).getNombre())
                .isEqualTo("Proyecto 2");
    }

    @Test
    public void eliminarEquipo() {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), usuario.getId());

        // WHEN
        equipoService.eliminarEquipo(equipo.getId());

        // THEN
        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();

        // El usuario ya no pertenece al equipo eliminado
        assertThat(equipoService.equiposUsuario(usuario.getId())).isEmpty();

        // El equipo ya no existe
        assertThatThrownBy(() -> equipoService.recuperarEquipo(equipo.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void crearEquipoConCreador() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("creador@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", usuario.getId());

        assertThat(equipo.getCreadorId()).isEqualTo(usuario.getId());
        assertThat(equipoService.puedeGestionarEquipo(equipo.getId(), usuario.getId())).isTrue();

        List<UsuarioData> miembros = equipoService.usuariosEquipo(equipo.getId());
        assertThat(miembros).extracting(UsuarioData::getId).contains(usuario.getId());
    }

    @Test
    public void puedeGestionarEquipo() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setPassword("123");
        admin.setAdministrador(true);
        admin = usuarioService.registrar(admin);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        assertThat(equipoService.puedeGestionarEquipo(equipo.getId(), creador.getId())).isTrue();
        assertThat(equipoService.puedeGestionarEquipo(equipo.getId(), admin.getId())).isTrue();
        assertThat(equipoService.puedeGestionarEquipo(equipo.getId(), miembro.getId())).isFalse();
    }

    @Test
    public void creadorPuedeSalirYEquipoQuedaSinCreador() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData otroAdmin = new UsuarioData();
        otroAdmin.setEmail("otroadmin@ua");
        otroAdmin.setPassword("123");
        otroAdmin = usuarioService.registrar(otroAdmin);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), otroAdmin.getId());
        equipoService.cambiarRolEquipo(
                equipo.getId(), otroAdmin.getId(), RolEquipo.ADMIN, creador.getId());

        equipoService.eliminarUsuarioDeEquipo(equipo.getId(), creador.getId());

        EquipoData equipoBD = equipoService.recuperarEquipo(equipo.getId());
        assertThat(equipoBD.getCreadorId()).isNull();
        assertThat(equipoService.usuariosEquipo(equipo.getId()))
                .extracting(UsuarioData::getId)
                .containsExactly(otroAdmin.getId());
        assertThat(equipoService.puedeGestionarEquipo(equipo.getId(), creador.getId())).isFalse();
    }

    @Test
    public void creadorPuedeExpulsarMiembro() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        equipoService.expulsarUsuarioDeEquipo(
                equipo.getId(), miembro.getId(), creador.getId());

        assertThat(equipoService.usuariosEquipo(equipo.getId()))
                .extracting(UsuarioData::getId)
                .doesNotContain(miembro.getId());
    }

    @Test
    public void miembroNoPuedeExpulsar() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData miembro1 = new UsuarioData();
        miembro1.setEmail("miembro1@ua");
        miembro1.setPassword("123");
        UsuarioData miembro1BD = usuarioService.registrar(miembro1);

        UsuarioData miembro2 = new UsuarioData();
        miembro2.setEmail("miembro2@ua");
        miembro2.setPassword("123");
        UsuarioData miembro2BD = usuarioService.registrar(miembro2);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro1BD.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro2BD.getId());

        assertThatThrownBy(() ->
                equipoService.expulsarUsuarioDeEquipo(
                        equipo.getId(), miembro2BD.getId(), miembro1BD.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void noSePuedeExpulsarCreador() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        UsuarioData creadorBD = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        UsuarioData miembroBD = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creadorBD.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembroBD.getId());

        assertThatThrownBy(() ->
                equipoService.expulsarUsuarioDeEquipo(
                        equipo.getId(), creadorBD.getId(), miembroBD.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void recuperarEquipoIncluyeNombreCreador() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador.setNombre("Creador");
        creador = usuarioService.registrar(creador);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        EquipoData equipoBD = equipoService.recuperarEquipo(equipo.getId());

        assertThat(equipoBD.getCreadorId()).isEqualTo(creador.getId());
        assertThat(equipoBD.getCreadorNombre()).isEqualTo("Creador");
    }

    @Test
    public void crearEquipoAsignaAdministradorAlCreador() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());

        assertThat(equipoService.rolEnEquipo(equipo.getId(), creador.getId()))
                .isEqualTo(RolEquipo.ADMIN);
    }

    @Test
    public void añadirUsuarioAEquipoEntraComoMiembro() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        assertThat(equipoService.rolEnEquipo(equipo.getId(), miembro.getId()))
                .isEqualTo(RolEquipo.MIEMBRO);
    }

    @Test
    public void administradorPuedeNombrarAdministrador() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        equipoService.cambiarRolEquipo(
                equipo.getId(), miembro.getId(), RolEquipo.ADMIN, creador.getId());

        assertThat(equipoService.rolEnEquipo(equipo.getId(), miembro.getId()))
                .isEqualTo(RolEquipo.ADMIN);
    }

    @Test
    public void administradorPuedeDegradarMiembro() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setPassword("123");
        admin = usuarioService.registrar(admin);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), admin.getId());
        equipoService.cambiarRolEquipo(
                equipo.getId(), admin.getId(), RolEquipo.ADMIN, creador.getId());

        equipoService.cambiarRolEquipo(
                equipo.getId(), admin.getId(), RolEquipo.MIEMBRO, creador.getId());

        assertThat(equipoService.rolEnEquipo(equipo.getId(), admin.getId()))
                .isEqualTo(RolEquipo.MIEMBRO);
    }

    @Test
    public void administradorNoCreadorPuedeCambiarRol() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setPassword("123");
        admin = usuarioService.registrar(admin);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), admin.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.cambiarRolEquipo(
                equipo.getId(), admin.getId(), RolEquipo.ADMIN, creador.getId());

        equipoService.cambiarRolEquipo(
                equipo.getId(), miembro.getId(), RolEquipo.ADMIN, admin.getId());

        assertThat(equipoService.rolEnEquipo(equipo.getId(), miembro.getId()))
                .isEqualTo(RolEquipo.ADMIN);
    }

    @Test
    public void creadorNoPuedeSerDegradado() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        final UsuarioData creadorBD = usuarioService.registrar(creador);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creadorBD.getId());

        assertThatThrownBy(() -> equipoService.cambiarRolEquipo(
                equipo.getId(), creadorBD.getId(), RolEquipo.MIEMBRO, creadorBD.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void miembroNoPuedeCambiarRol() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        final UsuarioData creadorBD = usuarioService.registrar(creador);

        UsuarioData miembro1 = new UsuarioData();
        miembro1.setEmail("miembro1@ua");
        miembro1.setPassword("123");
        final UsuarioData miembro1BD = usuarioService.registrar(miembro1);

        UsuarioData miembro2 = new UsuarioData();
        miembro2.setEmail("miembro2@ua");
        miembro2.setPassword("123");
        final UsuarioData miembro2BD = usuarioService.registrar(miembro2);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creadorBD.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro1BD.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro2BD.getId());

        assertThatThrownBy(() -> equipoService.cambiarRolEquipo(
                equipo.getId(), miembro2BD.getId(), RolEquipo.ADMIN, miembro1BD.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void administradorNoCreadorPuedeExpulsarMiembro() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador = usuarioService.registrar(creador);

        UsuarioData admin = new UsuarioData();
        admin.setEmail("admin@ua");
        admin.setPassword("123");
        admin = usuarioService.registrar(admin);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), admin.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());
        equipoService.cambiarRolEquipo(
                equipo.getId(), admin.getId(), RolEquipo.ADMIN, creador.getId());

        equipoService.expulsarUsuarioDeEquipo(
                equipo.getId(), miembro.getId(), admin.getId());

        assertThat(equipoService.usuariosEquipo(equipo.getId()))
                .extracting(UsuarioData::getId)
                .doesNotContain(miembro.getId());
    }

    @Test
    public void ultimoAdministradorNoPuedeSalir() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        final UsuarioData creadorBD = usuarioService.registrar(creador);

        EquipoData equipo = equipoService.crearEquipo("Proyecto 1", creadorBD.getId());

        assertThatThrownBy(() -> equipoService.eliminarUsuarioDeEquipo(
                equipo.getId(), creadorBD.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }
}