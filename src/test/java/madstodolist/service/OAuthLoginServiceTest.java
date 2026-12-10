package madstodolist.service;

import madstodolist.dto.UsuarioData;
import madstodolist.model.CuentaExterna;
import madstodolist.model.Usuario;
import madstodolist.repository.CuentaExternaRepository;
import madstodolist.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class OAuthLoginServiceTest {

    @Autowired
    private OAuthLoginService oAuthLoginService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CuentaExternaRepository cuentaExternaRepository;

    @Test
    public void loginExternoCreaUsuarioNuevoConfirmado() {
        OAuthUserData datos = new OAuthUserData("google", "sub-1", "nuevo@ua", "Nuevo Usuario", null);

        UsuarioData resultado = oAuthLoginService.procesarLoginExterno(datos);

        assertThat(resultado.getId()).isNotNull();
        assertThat(resultado.getEmail()).isEqualTo("nuevo@ua");
        assertThat(resultado.getNombre()).isEqualTo("Nuevo Usuario");
        assertThat(resultado.isConfirmado()).isTrue();

        Usuario usuario = usuarioRepository.findByEmail("nuevo@ua").orElse(null);
        assertThat(usuario).isNotNull();
        assertThat(usuario.isConfirmado()).isTrue();
        assertThat(usuario.getPassword()).isNotNull();

        assertThat(cuentaExternaRepository.findAll()).hasSize(1);
        CuentaExterna cuenta = cuentaExternaRepository.findByProviderAndProviderUserId("google", "sub-1").orElse(null);
        assertThat(cuenta).isNotNull();
        assertThat(cuenta.getUsuario().getId()).isEqualTo(resultado.getId());
    }

    @Test
    public void loginExternoRepetidoNoDuplicaUsuarioNiVinculo() {
        OAuthUserData datos = new OAuthUserData("github", "gh-100", "repetido@ua", "Repetido", null);

        UsuarioData primero = oAuthLoginService.procesarLoginExterno(datos);
        UsuarioData segundo = oAuthLoginService.procesarLoginExterno(datos);

        assertThat(segundo.getId()).isEqualTo(primero.getId());
        assertThat(usuarioRepository.findAll()).hasSize(1);
        assertThat(cuentaExternaRepository.findAll()).hasSize(1);
    }

    @Test
    public void loginExternoVinculaCuentaLocalExistentePorEmail() {
        Usuario local = new Usuario("local@ua");
        local.setNombre("Local");
        local.setPassword("123");
        local.setConfirmado(false);
        local = usuarioRepository.save(local);

        OAuthUserData datos = new OAuthUserData("google", "sub-local", "local@ua", "Local Google", null);

        UsuarioData resultado = oAuthLoginService.procesarLoginExterno(datos);

        assertThat(resultado.getId()).isEqualTo(local.getId());
        assertThat(usuarioRepository.findAll()).hasSize(1);

        Usuario actualizado = usuarioRepository.findById(local.getId()).orElse(null);
        assertThat(actualizado).isNotNull();
        assertThat(actualizado.isConfirmado()).isTrue();

        CuentaExterna vinculo = cuentaExternaRepository.findByProviderAndProviderUserId("google", "sub-local").orElse(null);
        assertThat(vinculo).isNotNull();
        assertThat(vinculo.getUsuario().getId()).isEqualTo(local.getId());
    }

    @Test
    public void loginExternoNoDuplicaAlVincularPorEmailYRepetir() {
        Usuario local = new Usuario("existe@ua");
        local.setNombre("Existe");
        local.setPassword("123");
        local.setConfirmado(true);
        usuarioRepository.save(local);

        OAuthUserData datos = new OAuthUserData("github", "gh-200", "existe@ua", "Existe GH", null);
        UsuarioData primera = oAuthLoginService.procesarLoginExterno(datos);
        UsuarioData segunda = oAuthLoginService.procesarLoginExterno(datos);

        assertThat(segunda.getId()).isEqualTo(primera.getId());
        assertThat(usuarioRepository.findAll()).hasSize(1);
        assertThat(cuentaExternaRepository.findAll()).hasSize(1);
    }

    @Test
    public void loginExternoFallaSinEmail() {
        OAuthUserData datos = new OAuthUserData("github", "gh-no-mail", null, "Sin Email", null);

        assertThatThrownBy(() -> oAuthLoginService.procesarLoginExterno(datos))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("correo electrónico");
    }

    @Test
    public void loginExternoFallaSiUsuarioBloqueado() {
        Usuario bloqueado = new Usuario("bloqueado@ua");
        bloqueado.setNombre("Bloqueado");
        bloqueado.setPassword("123");
        bloqueado.setConfirmado(true);
        bloqueado.setBloqueado(true);
        usuarioRepository.save(bloqueado);

        OAuthUserData datos = new OAuthUserData("google", "sub-bloq", "bloqueado@ua", "Bloq", null);

        assertThatThrownBy(() -> oAuthLoginService.procesarLoginExterno(datos))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("bloqueado");
    }

    @Test
    public void loginExternoConCuentaVinculadaABloqueadoFalla() {
        Usuario bloqueado = new Usuario("bloq2@ua");
        bloqueado.setNombre("Bloqueado2");
        bloqueado.setPassword("123");
        bloqueado.setConfirmado(true);
        bloqueado.setBloqueado(true);
        bloqueado = usuarioRepository.save(bloqueado);

        cuentaExternaRepository.save(new CuentaExterna(bloqueado, "google", "sub-bloq2", "bloq2@ua"));

        OAuthUserData datos = new OAuthUserData("google", "sub-bloq2", "bloq2@ua", "Bloq2", null);

        assertThatThrownBy(() -> oAuthLoginService.procesarLoginExterno(datos))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("bloqueado");
    }
}
