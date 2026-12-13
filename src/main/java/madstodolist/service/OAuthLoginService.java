package madstodolist.service;

import madstodolist.dto.UsuarioData;
import madstodolist.model.CuentaExterna;
import madstodolist.model.Usuario;
import madstodolist.repository.CuentaExternaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Optional;
import java.util.UUID;

@Service
public class OAuthLoginService {

    private static final Logger logger = LoggerFactory.getLogger(OAuthLoginService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private CuentaExternaRepository cuentaExternaRepository;
    @Autowired
    private AlmacenImagenesService almacenImagenesService;
    @Autowired
    private ModelMapper modelMapper;

    @Transactional
    public UsuarioData procesarLoginExterno(OAuthUserData datos) {
        if (datos.getProvider() == null || datos.getProviderUserId() == null) {
            throw new UsuarioServiceException("No se pudo identificar la cuenta del proveedor externo.");
        }

        Optional<CuentaExterna> existente = cuentaExternaRepository
                .findByProviderAndProviderUserId(datos.getProvider(), datos.getProviderUserId());
        if (existente.isPresent()) {
            Usuario usuario = existente.get().getUsuario();
            if (usuario.isBloqueado()) {
                throw new UsuarioServiceException("El acceso de este usuario está bloqueado.");
            }
            actualizarDatosSiFaltan(usuario, datos);
            return modelMapper.map(usuario, UsuarioData.class);
        }

        String email = normalizarEmail(datos.getEmail());
        if (email == null) {
            throw new UsuarioServiceException("El proveedor externo no ha facilitado un correo electrónico. No se puede iniciar sesión.");
        }

        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null) {
            usuario = crearUsuarioDesdeOAuth(datos, email);
        } else {
            // Vincular cuenta existente con el mismo email
            if (usuario.isBloqueado()) {
                throw new UsuarioServiceException("El acceso de este usuario está bloqueado.");
            }
            if (!usuario.isConfirmado()) {
                usuario.setConfirmado(true);
                usuario = usuarioRepository.save(usuario);
            }
            actualizarDatosSiFaltan(usuario, datos);
        }

        Optional<CuentaExterna> linkUsuarioProveedor = cuentaExternaRepository.findByUsuarioIdAndProvider(usuario.getId(), datos.getProvider());
        if (linkUsuarioProveedor.isPresent()) {
            CuentaExterna existenteLink = linkUsuarioProveedor.get();
            if (!datos.getProviderUserId().equals(existenteLink.getProviderUserId())) {
                throw new UsuarioServiceException("Esta cuenta ya está vinculada a otro usuario de " + nombreProveedor(datos.getProvider()) + ".");
            }
            // ya vinculado al mismo provider user id (no debería llegar aquí normalmente)
        } else {
            CuentaExterna cuenta = new CuentaExterna(usuario, datos.getProvider(), datos.getProviderUserId(), email);
            cuentaExternaRepository.save(cuenta);
        }

        return modelMapper.map(usuario, UsuarioData.class);
    }

    private Usuario crearUsuarioDesdeOAuth(OAuthUserData datos, String email) {
        Usuario usuario = new Usuario(email);
        usuario.setNombre(obtenerNombre(datos, email));
        usuario.setPassword(UUID.randomUUID().toString()); // no se usa para login externo
        usuario.setConfirmado(true); // cuentas OAuth se consideran verificadas
        usuario = usuarioRepository.save(usuario);
        descargarAvatarSiPosible(usuario, datos.getImagenUrl());
        return usuarioRepository.save(usuario);
    }

    private void actualizarDatosSiFaltan(Usuario usuario, OAuthUserData datos) {
        boolean cambiado = false;
        if ((usuario.getNombre() == null || usuario.getNombre().trim().isEmpty()) && datos.getNombre() != null) {
            usuario.setNombre(datos.getNombre().trim());
            cambiado = true;
        }
        if (usuario.getImagen() == null && datos.getImagenUrl() != null) {
            descargarAvatarSiPosible(usuario, datos.getImagenUrl());
            cambiado = true;
        }
        if (!usuario.isConfirmado()) {
            usuario.setConfirmado(true);
            cambiado = true;
        }
        if (cambiado) {
            usuarioRepository.save(usuario);
        }
    }

    private void descargarAvatarSiPosible(Usuario usuario, String imagenUrl) {
        if (imagenUrl == null || imagenUrl.trim().isEmpty()) return;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(imagenUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "ToDoList/1.0");
            if (conn.getResponseCode() != 200) return;
            String contentType = conn.getContentType();
            String ext = extensionPorTipo(contentType);
            if (ext == null) return;
            String contentTypeNormalizado = tipoNormalizado(contentType, ext);
            byte[] bytes = leerBytes(conn.getInputStream(), 2L * 1024L * 1024L);
            if (bytes == null || bytes.length == 0) return;
            final byte[] datos = bytes;
            final String nombre = "avatar-oauth." + ext;
            final String ct = contentTypeNormalizado;
            MultipartFile archivo = new MultipartFile() {
                @Override public String getName() { return "imagen"; }
                @Override public String getOriginalFilename() { return nombre; }
                @Override public String getContentType() { return ct; }
                @Override public boolean isEmpty() { return datos.length == 0; }
                @Override public long getSize() { return datos.length; }
                @Override public byte[] getBytes() { return datos; }
                @Override public InputStream getInputStream() { return new ByteArrayInputStream(datos); }
                @Override public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
                    java.nio.file.Files.write(dest.toPath(), datos);
                }
            };
            String guardado = almacenImagenesService.guardar(archivo);
            if (guardado != null) {
                usuario.setImagen(guardado);
            }
        } catch (Exception e) {
            logger.warn("No se pudo descargar avatar OAuth: {}", e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private byte[] leerBytes(InputStream in, long max) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        long total = 0;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > max) return null;
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private String extensionPorTipo(String contentType) {
        if (contentType == null) return null;
        String ct = contentType.toLowerCase();
        if (ct.contains("jpeg") || ct.contains("jpg")) return "jpg";
        if (ct.contains("png")) return "png";
        if (ct.contains("gif")) return "gif";
        return null;
    }

    private String tipoNormalizado(String contentType, String ext) {
        if ("png".equals(ext)) return "image/png";
        if ("gif".equals(ext)) return "image/gif";
        return "image/jpeg";
    }

    private String normalizarEmail(String email) {
        if (email == null) return null;
        String e = email.trim().toLowerCase();
        return e.isEmpty() ? null : e;
    }

    private String nombreProveedor(String p) {
        if ("google".equals(p)) return "Google";
        if ("github".equals(p)) return "GitHub";
        if ("apple".equals(p)) return "Apple";
        return p;
    }

    private String obtenerNombre(OAuthUserData datos, String email) {
        if (datos.getNombre() != null && !datos.getNombre().trim().isEmpty()) {
            return datos.getNombre().trim();
        }
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }
}
