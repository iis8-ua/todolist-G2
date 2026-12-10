package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.service.OAuthLoginService;
import madstodolist.service.OAuthUserData;
import madstodolist.service.UsuarioService;
import madstodolist.service.UsuarioServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.math.BigInteger;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.*;

@Controller
public class OAuthController {

    private static final Logger logger = LoggerFactory.getLogger(OAuthController.class);
    private static final String SESSION_STATE = "oauth_state_";
    private static final String SESSION_PROVIDER = "oauth_provider_";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private OAuthLoginService oAuthLoginService;
    @Autowired
    private ManagerUserSession managerUserSession;
    @Autowired
    private UsuarioService usuarioService;

    @Value("${app.oauth.google.client-id:}")
    private String googleClientId;
    @Value("${app.oauth.google.client-secret:}")
    private String googleClientSecret;
    @Value("${app.oauth.google.scope:openid profile email}")
    private String googleScope;

    @Value("${app.oauth.github.client-id:}")
    private String githubClientId;
    @Value("${app.oauth.github.client-secret:}")
    private String githubClientSecret;
    @Value("${app.oauth.github.scope:read:user user:email}")
    private String githubScope;

    @Value("${app.oauth.apple.client-id:}")
    private String appleClientId;
    @Value("${app.oauth.apple.client-secret:}")
    private String appleClientSecret;
    @Value("${app.oauth.apple.scope:name email}")
    private String appleScope;
    @Value("${app.oauth.apple.team-id:}")
    private String appleTeamId;
    @Value("${app.oauth.apple.key-id:}")
    private String appleKeyId;
    @Value("${app.oauth.apple.private-key:}")
    private String applePrivateKey;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Autowired
    private RestTemplate restTemplate;

    @GetMapping("/oauth2/authorization/{provider}")
    public String autorizar(@PathVariable String provider, HttpSession session, RedirectAttributes flash) {
        String p = normalizarProvider(provider);
        if (p == null) {
            flash.addFlashAttribute("error", "Proveedor de inicio de sesión no soportado.");
            return "redirect:/login";
        }
        if (!estaConfigurado(p)) {
            flash.addFlashAttribute("error", "El inicio de sesión con " + nombreProveedor(p)
                    + " no está configurado en este entorno.");
            return "redirect:/login";
        }

        String state = nuevoState();
        session.setAttribute(SESSION_STATE + p, state);
        session.setAttribute(SESSION_PROVIDER + p, p);

        String redirectUri = callbackUrl(p);
        String url;
        if ("google".equals(p)) {
            url = "https://accounts.google.com/o/oauth2/v2/auth"
                    + "?client_id=" + enc(googleClientId)
                    + "&redirect_uri=" + enc(redirectUri)
                    + "&response_type=code"
                    + "&scope=" + enc(googleScope)
                    + "&state=" + enc(state)
                    + "&prompt=select_account";
        } else if ("github".equals(p)) {
            url = "https://github.com/login/oauth/authorize"
                    + "?client_id=" + enc(githubClientId)
                    + "&redirect_uri=" + enc(redirectUri)
                    + "&scope=" + enc(githubScope)
                    + "&state=" + enc(state)
                    + "&allow_signup=true";
        } else { // apple
            url = "https://appleid.apple.com/auth/authorize"
                    + "?client_id=" + enc(appleClientId)
                    + "&redirect_uri=" + enc(redirectUri)
                    + "&response_type=code"
                    + "&response_mode=form_post"
                    + "&scope=" + enc(appleScope)
                    + "&state=" + enc(state);
        }
        return "redirect:" + url;
    }

    @GetMapping("/login/oauth2/code/{provider}")
    public String callbackGet(@PathVariable String provider,
                           @RequestParam(value = "code", required = false) String code,
                           @RequestParam(value = "state", required = false) String state,
                           @RequestParam(value = "error", required = false) String error,
                           @RequestParam(value = "error_description", required = false) String errorDescription,
                           @RequestParam(value = "user", required = false) String user,
                           HttpSession session,
                           RedirectAttributes flash) {
        return procesarCallback(provider, code, state, error, errorDescription, user, session, flash);
    }

    @PostMapping("/login/oauth2/code/{provider}")
    public String callbackPost(@PathVariable String provider,
                           @RequestParam(value = "code", required = false) String code,
                           @RequestParam(value = "state", required = false) String state,
                           @RequestParam(value = "error", required = false) String error,
                           @RequestParam(value = "error_description", required = false) String errorDescription,
                           @RequestParam(value = "user", required = false) String user,
                           HttpSession session,
                           RedirectAttributes flash) {
        return procesarCallback(provider, code, state, error, errorDescription, user, session, flash);
    }

    private String procesarCallback(String provider,
                           String code,
                           String state,
                           String error,
                           String errorDescription,
                           String userJson,
                           HttpSession session,
                           RedirectAttributes flash) {
        String p = normalizarProvider(provider);
        if (p == null) {
            flash.addFlashAttribute("error", "Proveedor de inicio de sesión no soportado.");
            return "redirect:/login";
        }

        String esperado = (String) session.getAttribute(SESSION_STATE + p);
        session.removeAttribute(SESSION_STATE + p);
        session.removeAttribute(SESSION_PROVIDER + p);

        if (StringUtils.hasText(error)) {
            logger.info("OAuth {} cancelado/error: {} {}", p, error, errorDescription);
            String msg = "access_denied".equals(error)
                    ? "Has cancelado el inicio de sesión con " + nombreProveedor(p) + "."
                    : "No se pudo iniciar sesión con " + nombreProveedor(p) + ".";
            flash.addFlashAttribute("error", msg);
            return "redirect:/login";
        }

        if (!StringUtils.hasText(code) || !StringUtils.hasText(state) || esperado == null || !esperado.equals(state)) {
            flash.addFlashAttribute("error", "La sesión de inicio de sesión ha caducado o no es válida. Inténtalo de nuevo.");
            return "redirect:/login";
        }

        try {
            OAuthUserData datos = obtenerDatosUsuario(p, code, userJson);
            UsuarioData usuario = oAuthLoginService.procesarLoginExterno(datos);

            if (usuario.isBloqueado()) {
                flash.addFlashAttribute("error", "El acceso de este usuario está bloqueado.");
                return "redirect:/login";
            }

            managerUserSession.logearUsuario(usuario.getId());
            if (usuario.isAdministrador()) {
                return "redirect:/registrados";
            }
            return "redirect:/usuarios/" + usuario.getId() + "/tareas";
        } catch (UsuarioServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/login";
        } catch (Exception e) {
            logger.warn("Error en callback OAuth {}: {}", p, e.getMessage());
            flash.addFlashAttribute("error", "No se pudo completar el inicio de sesión con " + nombreProveedor(p) + ".");
            return "redirect:/login";
        }
    }

    private OAuthUserData obtenerDatosUsuario(String provider, String code, String userJson) {
        if ("google".equals(provider)) return obtenerGoogle(code);
        if ("github".equals(provider)) return obtenerGithub(code);
        return obtenerAppleConIdToken(code, userJson);
    }

    private OAuthUserData obtenerGoogle(String code) {
        String token = intercambiarToken(
                "https://oauth2.googleapis.com/token",
                googleClientId, googleClientSecret, code, callbackUrl("google"), null);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        ResponseEntity<Map<String, Object>> resp = restTemplate.exchange(
                "https://openidconnect.googleapis.com/v1/userinfo",
                HttpMethod.GET, new HttpEntity<Void>(headers),
                new ParameterizedTypeReference<Map<String, Object>>() {});
        Map<String, Object> body = resp.getBody();
        if (body == null) throw new UsuarioServiceException("No se pudo obtener el perfil de Google.");
        String sub = asString(body.get("sub"));
        String email = asString(body.get("email"));
        String nombre = asString(body.get("name"));
        String picture = asString(body.get("picture"));
        Object verified = body.get("email_verified");
        if (verified instanceof Boolean && !((Boolean) verified)) {
            throw new UsuarioServiceException("El correo de Google no está verificado. Verifícalo antes de iniciar sesión.");
        }
        if (!StringUtils.hasText(sub)) throw new UsuarioServiceException("Google no devolvió un identificador de usuario.");
        return new OAuthUserData("google", sub, email, nombre, picture);
    }

    private OAuthUserData obtenerGithub(String code) {
        String token = intercambiarTokenGithub(code);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("User-Agent", "ToDoList");
        HttpEntity<Void> entity = new HttpEntity<Void>(headers);

        ResponseEntity<Map<String, Object>> resp = restTemplate.exchange(
                "https://api.github.com/user", HttpMethod.GET, entity,
                new ParameterizedTypeReference<Map<String, Object>>() {});
        Map<String, Object> body = resp.getBody();
        if (body == null) throw new UsuarioServiceException("No se pudo obtener el perfil de GitHub.");
        String id = body.get("id") == null ? null : String.valueOf(body.get("id"));
        String email = asString(body.get("email"));
        String nombre = asString(body.get("name"));
        String login = asString(body.get("login"));
        String avatar = asString(body.get("avatar_url"));

        if (!StringUtils.hasText(email)) {
            email = obtenerEmailGithub(entity);
        }
        if (!StringUtils.hasText(nombre)) nombre = login;
        if (!StringUtils.hasText(id)) throw new UsuarioServiceException("GitHub no devolvió un identificador de usuario.");
        if (!StringUtils.hasText(email)) {
            throw new UsuarioServiceException("GitHub no ha facilitado un correo verificado. Añade/verifica un email en GitHub o usa otro método.");
        }
        return new OAuthUserData("github", id, email, nombre, avatar);
    }

    private String obtenerEmailGithub(HttpEntity<Void> entity) {
        try {
            ResponseEntity<List<Map<String, Object>>> resp = restTemplate.exchange(
                    "https://api.github.com/user/emails", HttpMethod.GET, entity,
                    new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            List<Map<String, Object>> emails = resp.getBody();
            if (emails == null) return null;
            String fallback = null;
            for (Map<String, Object> e : emails) {
                String mail = asString(e.get("email"));
                boolean primary = Boolean.TRUE.equals(e.get("primary"));
                boolean verified = Boolean.TRUE.equals(e.get("verified"));
                if (mail == null) continue;
                if (primary && verified) return mail;
                if (verified && fallback == null) fallback = mail;
            }
            return fallback;
        } catch (Exception e) {
            logger.warn("No se pudo obtener email de GitHub: {}", e.getMessage());
            return null;
        }
    }


    private OAuthUserData obtenerAppleConIdToken(String code, String userJson) {
        String clientSecret = resolverAppleClientSecret();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", callbackUrl("apple"));
        form.add("client_id", appleClientId);
        form.add("client_secret", clientSecret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        try {
            ResponseEntity<Map<String, Object>> resp = restTemplate.exchange(
                    "https://appleid.apple.com/auth/token", HttpMethod.POST,
                    new HttpEntity<MultiValueMap<String, String>>(form, headers),
                    new ParameterizedTypeReference<Map<String, Object>>() {});
            Map<String, Object> body = resp.getBody();
            if (body == null) throw new UsuarioServiceException("Respuesta vacía de Apple.");
            String idToken = asString(body.get("id_token"));
            if (!StringUtils.hasText(idToken)) throw new UsuarioServiceException("Apple no devolvió id_token.");
            Map<String, Object> claims = decodificarJwtPayload(idToken);
            String sub = asString(claims.get("sub"));
            String email = asString(claims.get("email"));
            if (!StringUtils.hasText(sub)) throw new UsuarioServiceException("Apple no devolvió un identificador de usuario.");
            String nombre = extraerNombreApple(userJson);
            if (!StringUtils.hasText(nombre) && StringUtils.hasText(email)) {
                int at = email.indexOf('@');
                nombre = at > 0 ? email.substring(0, at) : email;
            }
            return new OAuthUserData("apple", sub, email, nombre, null);
        } catch (RestClientException e) {
            logger.warn("Error intercambiando token Apple: {}", e.getMessage());
            throw new UsuarioServiceException("No se pudo validar la respuesta de Apple.");
        }
    }

    private String extraerNombreApple(String userJson) {
        if (!StringUtils.hasText(userJson)) return null;
        // Apple envía: {"name":{"firstName":"...","lastName":"..."},"email":"..."}
        String first = extraerJsonAnidado(userJson, "firstName");
        String last = extraerJsonAnidado(userJson, "lastName");
        String nombre = ((first == null ? "" : first.trim()) + " " + (last == null ? "" : last.trim())).trim();
        return nombre.isEmpty() ? null : nombre;
    }

    private String extraerJsonAnidado(String json, String key) {
        // reutiliza extracción simple por clave
        return extraerJson(json, key);
    }

    private String resolverAppleClientSecret() {
        if (StringUtils.hasText(appleClientSecret)) {
            return appleClientSecret.trim();
        }
        if (!StringUtils.hasText(appleTeamId) || !StringUtils.hasText(appleKeyId) || !StringUtils.hasText(applePrivateKey)) {
            throw new UsuarioServiceException("Apple no está configurado: falta client-secret o (team-id, key-id, private-key).");
        }
        try {
            String pem = applePrivateKey.trim()
                    .replace("\\n", "\n")
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] pkcs8 = Base64.getDecoder().decode(pem);
            KeyFactory kf = KeyFactory.getInstance("EC");
            ECPrivateKey privateKey = (ECPrivateKey) kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));

            long now = Instant.now().getEpochSecond();
            long exp = now + 60L * 60L * 24L * 180L; // max 6 months
            String header = base64Url(json("{\"alg\":\"ES256\",\"kid\":\"" + escape(appleKeyId.trim()) + "\"}"));
            String payload = base64Url(json("{\"iss\":\"" + escape(appleTeamId.trim()) + "\","
                    + "\"iat\":" + now + ","
                    + "\"exp\":" + exp + ","
                    + "\"aud\":\"https://appleid.apple.com\","
                    + "\"sub\":\"" + escape(appleClientId.trim()) + "\"}"));
            String signingInput = header + "." + payload;

            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initSign(privateKey);
            sig.update(signingInput.getBytes(StandardCharsets.UTF_8));
            byte[] der = sig.sign();
            byte[] jose = derToJose(der, 64);
            return signingInput + "." + base64UrlBytes(jose);
        } catch (UsuarioServiceException e) {
            throw e;
        } catch (Exception e) {
            logger.warn("No se pudo generar client_secret de Apple: {}", e.getMessage());
            throw new UsuarioServiceException("No se pudo generar el client_secret de Apple. Revisa APPLE_TEAM_ID/APPLE_KEY_ID/APPLE_PRIVATE_KEY.");
        }
    }

    private String json(String s) { return s; }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String base64Url(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private String base64UrlBytes(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private byte[] derToJose(byte[] der, int size) {
        // DER: 30 len 02 rLen r 02 sLen s
        if (der.length == size) return der;
        int offset = 0;
        if (der[offset++] != 0x30) throw new IllegalArgumentException("Firma DER inválida");
        int len = der[offset++] & 0xff;
        if (len > 0x80) offset += (len - 0x80);
        if (der[offset++] != 0x02) throw new IllegalArgumentException("Firma DER inválida");
        int rLen = der[offset++] & 0xff;
        byte[] r = Arrays.copyOfRange(der, offset, offset + rLen);
        offset += rLen;
        if (der[offset++] != 0x02) throw new IllegalArgumentException("Firma DER inválida");
        int sLen = der[offset++] & 0xff;
        byte[] s = Arrays.copyOfRange(der, offset, offset + sLen);

        byte[] out = new byte[size];
        copyUnsigned(r, out, 0, size / 2);
        copyUnsigned(s, out, size / 2, size / 2);
        return out;
    }

    private void copyUnsigned(byte[] src, byte[] dst, int dstPos, int len) {
        int srcPos = 0;
        while (srcPos < src.length - 1 && src[srcPos] == 0) srcPos++;
        int copyLen = Math.min(src.length - srcPos, len);
        System.arraycopy(src, srcPos, dst, dstPos + len - copyLen, copyLen);
    }

    private String intercambiarToken(String tokenUrl, String clientId, String clientSecret,
                                     String code, String redirectUri, String authMode) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        try {
            ResponseEntity<Map<String, Object>> resp = restTemplate.exchange(
                    tokenUrl, HttpMethod.POST,
                    new HttpEntity<MultiValueMap<String, String>>(form, headers),
                    new ParameterizedTypeReference<Map<String, Object>>() {});
            Map<String, Object> body = resp.getBody();
            if (body == null || !StringUtils.hasText(asString(body.get("access_token")))) {
                throw new UsuarioServiceException("No se pudo obtener el token de acceso del proveedor.");
            }
            return asString(body.get("access_token"));
        } catch (RestClientException e) {
            logger.warn("Error intercambiando token en {}: {}", tokenUrl, e.getMessage());
            throw new UsuarioServiceException("No se pudo completar la autenticación con el proveedor externo.");
        }
    }

    private String intercambiarTokenGithub(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", githubClientId);
        form.add("client_secret", githubClientSecret);
        form.add("code", code);
        form.add("redirect_uri", callbackUrl("github"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        try {
            ResponseEntity<Map<String, Object>> resp = restTemplate.exchange(
                    "https://github.com/login/oauth/access_token", HttpMethod.POST,
                    new HttpEntity<MultiValueMap<String, String>>(form, headers),
                    new ParameterizedTypeReference<Map<String, Object>>() {});
            Map<String, Object> body = resp.getBody();
            String token = body == null ? null : asString(body.get("access_token"));
            if (!StringUtils.hasText(token)) {
                throw new UsuarioServiceException("No se pudo obtener el token de acceso de GitHub.");
            }
            return token;
        } catch (RestClientException e) {
            logger.warn("Error token GitHub: {}", e.getMessage());
            throw new UsuarioServiceException("No se pudo completar la autenticación con GitHub.");
        }
    }

    private Map<String, Object> decodificarJwtPayload(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) return Collections.emptyMap();
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            // parseo mínimo JSON plano (sin dependencia extra): extraemos campos conocidos
            String json = new String(decoded, StandardCharsets.UTF_8);
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("sub", extraerJson(json, "sub"));
            map.put("email", extraerJson(json, "email"));
            map.put("name", extraerJson(json, "name"));
            return map;
        } catch (Exception e) {
            logger.warn("No se pudo decodificar id_token: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    private String extraerJson(String json, String key) {
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + needle.length());
        if (colon < 0) return null;
        int j = colon + 1;
        while (j < json.length() && Character.isWhitespace(json.charAt(j))) j++;
        if (j >= json.length()) return null;
        if (json.charAt(j) == '"') {
            int end = json.indexOf('"', j + 1);
            if (end < 0) return null;
            return json.substring(j + 1, end);
        }
        int end = j;
        while (end < json.length() && ",}\n\r\t ".indexOf(json.charAt(end)) == -1) end++;
        return json.substring(j, end);
    }

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private String normalizarProvider(String provider) {
        if (provider == null) return null;
        String p = provider.trim().toLowerCase(Locale.ROOT);
        if ("google".equals(p) || "github".equals(p)) return p;
        return null;
    }

    private String nombreProveedor(String p) {
        if ("google".equals(p)) return "Google";
        if ("github".equals(p)) return "GitHub";
        if ("apple".equals(p)) return "Apple";
        return p;
    }

    private boolean estaConfigurado(String p) {
        if ("google".equals(p)) return StringUtils.hasText(googleClientId) && StringUtils.hasText(googleClientSecret);
        if ("github".equals(p)) return StringUtils.hasText(githubClientId) && StringUtils.hasText(githubClientSecret);
        if ("apple".equals(p)) {
            return StringUtils.hasText(appleClientId)
                    && (StringUtils.hasText(appleClientSecret)
                    || (StringUtils.hasText(appleTeamId) && StringUtils.hasText(appleKeyId) && StringUtils.hasText(applePrivateKey)));
        }
        return false;
    }

    private String callbackUrl(String provider) {
        String base = baseUrl;
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return base + "/login/oauth2/code/" + provider;
    }

    private String nuevoState() {
        return new BigInteger(130, RANDOM).toString(32);
    }

    private String enc(String v) {
        try {
            return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }
}
