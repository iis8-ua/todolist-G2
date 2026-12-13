package madstodolist.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AlmacenImagenesServiceTest {

    private final AlmacenImagenesService almacen =
            new AlmacenImagenesService("target/test-images");

    @Test
    public void guardaYeliminaImagenValida() throws Exception {
        BufferedImage imagen = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", salida);

        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen",
                "avatar.png",
                "image/png",
                salida.toByteArray()
        );

        String nombre = almacen.guardar(archivo);

        assertThat(nombre).isNotNull();
        assertThat(Files.exists(almacen.getDirectorio().resolve(nombre))).isTrue();

        almacen.eliminar(nombre);

        assertThat(Files.exists(almacen.getDirectorio().resolve(nombre))).isFalse();
    }

    @Test
    public void rechazaArchivoQueNoEsImagen() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen",
                "nota.txt",
                "text/plain",
                "esto no es una imagen".getBytes()
        );

        assertThatThrownBy(() -> almacen.guardar(archivo))
                .isInstanceOf(ImagenServiceException.class);
    }

    @Test
    public void rechazaImagenDemasiadoGrande() {
        byte[] contenido = new byte[(2 * 1024 * 1024) + 1];

        MockMultipartFile archivo = new MockMultipartFile(
                "archivoImagen",
                "grande.png",
                "image/png",
                contenido
        );

        assertThatThrownBy(() -> almacen.guardar(archivo))
                .isInstanceOf(ImagenServiceException.class);
    }
}