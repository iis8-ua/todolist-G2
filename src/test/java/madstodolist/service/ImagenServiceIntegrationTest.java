package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.jdbc.Sql;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ImagenServiceIntegrationTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private AlmacenImagenesService almacenImagenesService;

    private UsuarioData registrarUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("imagen@ua");
        usuario.setNombre("Usuario Imagen");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario);
    }

    private MockMultipartFile imagenPng(String nombre) throws IOException {
        BufferedImage imagen = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", salida);
        return new MockMultipartFile(
                "archivoImagen", nombre, "image/png", salida.toByteArray());
    }

    private boolean existe(String nombre) {
        return Files.exists(almacenImagenesService.getDirectorio().resolve(nombre));
    }

    @Test
    public void usuarioGuardaReemplazaYEliminaImagenDePerfil() throws Exception {
        UsuarioData usuario = registrarUsuario();

        UsuarioData conImagen = usuarioService.actualizarPerfil(
                usuario.getId(), usuario.getEmail(), usuario.getNombre(), null,
                imagenPng("avatar-1.png"), false);

        String primeraImagen = conImagen.getImagen();
        assertThat(primeraImagen).isNotNull();
        assertThat(existe(primeraImagen)).isTrue();

        UsuarioData reemplazada = usuarioService.actualizarPerfil(
                usuario.getId(), usuario.getEmail(), usuario.getNombre(), null,
                imagenPng("avatar-2.png"), false);

        String segundaImagen = reemplazada.getImagen();
        assertThat(segundaImagen).isNotNull().isNotEqualTo(primeraImagen);
        assertThat(existe(segundaImagen)).isTrue();
        assertThat(existe(primeraImagen)).isFalse();

        UsuarioData sinImagen = usuarioService.actualizarPerfil(
                usuario.getId(), usuario.getEmail(), usuario.getNombre(), null,
                null, true);

        assertThat(sinImagen.getImagen()).isNull();
        assertThat(existe(segundaImagen)).isFalse();
        assertThat(usuarioService.findById(usuario.getId()).getImagen()).isNull();
    }

    @Test
    public void usuarioRechazaImagenConFormatoNoPermitido() {
        UsuarioData usuario = registrarUsuario();
        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen", "nota.txt", "text/plain", "no es imagen".getBytes());

        assertThatThrownBy(() -> usuarioService.actualizarPerfil(
                usuario.getId(), usuario.getEmail(), usuario.getNombre(), null,
                archivo, false))
                .isInstanceOf(UsuarioServiceException.class)
                .hasMessageContaining("formato");
    }

    @Test
    public void equipoCreaReemplazaYEliminaImagen() throws Exception {
        EquipoData equipo = equipoService.crearEquipo(
                "Equipo con imagen", imagenPng("equipo-1.png"));

        String primeraImagen = equipo.getImagen();
        assertThat(primeraImagen).isNotNull();
        assertThat(existe(primeraImagen)).isTrue();

        EquipoData actualizado = equipoService.renombrarEquipo(
                equipo.getId(), "Equipo renombrado", imagenPng("equipo-2.png"), false);

        String segundaImagen = actualizado.getImagen();
        assertThat(segundaImagen).isNotNull().isNotEqualTo(primeraImagen);
        assertThat(existe(segundaImagen)).isTrue();
        assertThat(existe(primeraImagen)).isFalse();

        EquipoData sinImagen = equipoService.renombrarEquipo(
                equipo.getId(), "Equipo renombrado", null, true);

        assertThat(sinImagen.getImagen()).isNull();
        assertThat(existe(segundaImagen)).isFalse();
    }

    @Test
    public void eliminarEquipoEliminaSuImagen() throws Exception {
        EquipoData equipo = equipoService.crearEquipo(
                "Equipo borrado", imagenPng("equipo-borrado.png"));

        String imagen = equipo.getImagen();
        assertThat(existe(imagen)).isTrue();

        equipoService.eliminarEquipo(equipo.getId());

        assertThat(existe(imagen)).isFalse();
        assertThatThrownBy(() -> equipoService.recuperarEquipo(equipo.getId()))
                .isInstanceOf(EquipoServiceException.class);
    }

    @Test
    public void equipoRechazaImagenConFormatoNoPermitido() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen", "nota.txt", "text/plain", "no es imagen".getBytes());

        assertThatThrownBy(() -> equipoService.crearEquipo("Equipo inválido", archivo))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("formato");

        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();
    }
}
