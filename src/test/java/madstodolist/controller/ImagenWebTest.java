package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.AlmacenImagenesService;
import madstodolist.service.EquipoService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ImagenWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private AlmacenImagenesService almacenImagenesService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private UsuarioData registrarUsuario(boolean administrador) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(administrador ? "admin@ua" : "usuario@ua");
        usuario.setNombre(administrador ? "Administrador" : "Usuario");
        usuario.setPassword("123");
        usuario.setAdministrador(administrador);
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
    public void subirYQuitarImagenDePerfilDesdeLaCuenta() throws Exception {
        UsuarioData usuario = registrarUsuario(false);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        mockMvc.perform(multipart("/cuenta/editar")
                        .file(imagenPng("avatar.png"))
                        .param("email", usuario.getEmail())
                        .param("nombre", "Nombre con imagen"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));

        UsuarioData actualizado = usuarioService.findById(usuario.getId());
        String imagen = actualizado.getImagen();
        assertThat(imagen).isNotNull();
        assertThat(existe(imagen)).isTrue();

        mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/imagenes/" + imagen)));

        mockMvc.perform(multipart("/cuenta/editar")
                        .param("email", usuario.getEmail())
                        .param("nombre", "Nombre sin imagen")
                        .param("eliminarImagen", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));

        assertThat(usuarioService.findById(usuario.getId()).getImagen()).isNull();
        assertThat(existe(imagen)).isFalse();

        mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/img/avatar-usuario.svg")));
    }

    @Test
    public void subirImagenInvalidaMuestraErrorEnElFormulario() throws Exception {
        UsuarioData usuario = registrarUsuario(false);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen", "nota.txt", "text/plain", "no es imagen".getBytes());

        mockMvc.perform(multipart("/cuenta/editar")
                        .file(archivo)
                        .param("email", usuario.getEmail())
                        .param("nombre", "Usuario"))
                .andExpect(status().isOk())
                .andExpect(view().name("formEditarPerfil"))
                .andExpect(content().string(
                        containsString("formato de la imagen no está permitido")));
    }

    @Test
    public void crearEditarYEliminarEquipoConImagen() throws Exception {
        UsuarioData admin = registrarUsuario(true);
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        mockMvc.perform(multipart("/equipos/nueva")
                        .file(imagenPng("equipo.png"))
                        .param("nombre", "Equipo con imagen"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"));

        EquipoData equipo = equipoService.findAllOrdenadoPorNombre().get(0);
        String primeraImagen = equipo.getImagen();
        assertThat(primeraImagen).isNotNull();
        assertThat(existe(primeraImagen)).isTrue();

        mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/imagenes/" + primeraImagen)));

        mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/imagenes/" + primeraImagen)));

        mockMvc.perform(multipart("/equipos/" + equipo.getId() + "/editar")
                        .file(imagenPng("equipo-2.png"))
                        .param("nombre", "Equipo con imagen"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"));

        EquipoData conNuevaImagen = equipoService.recuperarEquipo(equipo.getId());
        String segundaImagen = conNuevaImagen.getImagen();
        assertThat(segundaImagen).isNotEqualTo(primeraImagen);
        assertThat(existe(primeraImagen)).isFalse();
        assertThat(existe(segundaImagen)).isTrue();

        mockMvc.perform(multipart("/equipos/" + equipo.getId() + "/editar")
                        .param("nombre", "Equipo con imagen")
                        .param("eliminarImagen", "true"))
                .andExpect(status().is3xxRedirection());

        assertThat(equipoService.recuperarEquipo(equipo.getId()).getImagen()).isNull();
        assertThat(existe(segundaImagen)).isFalse();

        mockMvc.perform(get("/equipos/" + equipo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/img/equipo.svg")));

        mockMvc.perform(delete("/equipos/" + equipo.getId()))
                .andExpect(status().isOk());
        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();
    }

    @Test
    public void crearEquipoConImagenInvalidaMuestraError() throws Exception {
        UsuarioData admin = registrarUsuario(true);
        when(managerUserSession.usuarioLogeado()).thenReturn(admin.getId());

        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen", "nota.txt", "text/plain", "no es imagen".getBytes());

        mockMvc.perform(multipart("/equipos/nueva")
                        .file(archivo)
                        .param("nombre", "Equipo inválido"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevoEquipo"))
                .andExpect(content().string(
                        containsString("formato de la imagen no está permitido")));

        assertThat(equipoService.findAllOrdenadoPorNombre()).isEmpty();
    }
}
