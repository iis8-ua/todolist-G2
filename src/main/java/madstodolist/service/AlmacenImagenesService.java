package madstodolist.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AlmacenImagenesService {

    private static final Logger logger = LoggerFactory.getLogger(AlmacenImagenesService.class);

    private static final long TAMANO_MAXIMO = 2L * 1024L * 1024L; // 2 MB

    private static final List<String> TIPOS_PERMITIDOS = Arrays.asList(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/gif"
    );

    private static final List<String> EXTENSIONES_PERMITIDAS = Arrays.asList(
            "jpg",
            "jpeg",
            "png",
            "gif"
    );

    private final Path directorio;

    public AlmacenImagenesService(
            @Value("${app.imagenes.directorio:uploads}") String directorio) {

        this.directorio = Paths.get(directorio).toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se pudo crear el directorio de imágenes: " + this.directorio, e);
        }
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }

        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new ImagenServiceException("La imagen no puede superar los 2 MB");
        }

        String tipoContenido = archivo.getContentType();
        if (tipoContenido == null
                || !TIPOS_PERMITIDOS.contains(tipoContenido.toLowerCase(Locale.ROOT))) {
            throw new ImagenServiceException(
                    "El formato de la imagen no está permitido. Usa JPG, PNG o GIF");
        }

        String extension = obtenerExtension(archivo.getOriginalFilename());
        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new ImagenServiceException(
                    "La extensión de la imagen no está permitida. Usa JPG, PNG o GIF");
        }

        try (InputStream entrada = archivo.getInputStream()) {
            if (ImageIO.read(entrada) == null) {
                throw new ImagenServiceException("El archivo no es una imagen válida");
            }
        } catch (IOException e) {
            throw new ImagenServiceException("No se pudo leer la imagen");
        }

        String nombreArchivo = UUID.randomUUID().toString() + "." + extension;
        Path destino = directorio.resolve(nombreArchivo).normalize();

        if (!destino.startsWith(directorio)) {
            throw new ImagenServiceException("Nombre de archivo no válido");
        }

        try (InputStream entrada = archivo.getInputStream()) {
            Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ImagenServiceException("No se pudo guardar la imagen");
        }

        return nombreArchivo;
    }

    public void eliminar(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.trim().isEmpty()) {
            return;
        }

        Path archivo = directorio.resolve(nombreArchivo).normalize();

        if (!archivo.startsWith(directorio)) {
            return;
        }

        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            logger.warn("No se pudo eliminar la imagen {}", nombreArchivo, e);
        }
    }

    public Path getDirectorio() {
        return directorio;
    }

    private String obtenerExtension(String nombreOriginal) {
        if (nombreOriginal == null) {
            return "";
        }

        int punto = nombreOriginal.lastIndexOf('.');
        if (punto < 0 || punto == nombreOriginal.length() - 1) {
            return "";
        }

        return nombreOriginal.substring(punto + 1).toLowerCase(Locale.ROOT);
    }
}
