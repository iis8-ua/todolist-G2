package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.model.CuentaExterna;
import madstodolist.model.Usuario;
import madstodolist.repository.CuentaExternaRepository;
import madstodolist.repository.UsuarioRepository;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.oauth.google.client-id=google-client-id",
        "app.oauth.google.client-secret=google-client-secret",
        "app.oauth.github.client-id=github-client-id",
        "app.oauth.github.client-secret=github-client-secret",
        "app.base-url=http://localhost:8080"
})
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class OAuthWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CuentaExternaRepository cuentaExternaRepository;

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private RestTemplate restTemplate;

    @MockBean
    private ManagerUserSession managerUserSession;

    @BeforeEach
    public void setup() {
        reset(restTemplate, managerUserSession);
    }

    @Test
    public void loginMuestraBotonesGoogleYGithubYNoApple() throws Exception {
        this.mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/oauth2/authorization/google")))
                .andExpect(content().string(containsString("/oauth2/authorization/github")))
                .andExpect(content().string(not(containsString("/oauth2/authorization/apple"))))
                .andExpect(content().string(not(containsString("Continuar con Apple"))));
    }

    @Test
    public void registroMuestraBotonesGoogleYGithubYNoApple() throws Exception {
        this.mockMvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/oauth2/authorization/google")))
                .andExpect(content().string(containsString("/oauth2/authorization/github")))
                .andExpect(content().string(not(containsString("/oauth2/authorization/apple"))));
    }

    @Test
    public void autorizarGoogleRedirigeAProveedorConState() throws Exception {
        MvcResult result = this.mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("https://accounts.google.com/o/oauth2/v2/auth")))
                .andExpect(header().string("Location", containsString("client_id=google-client-id")))
                .andExpect(header().string("Location", containsString("state=")))
                .andReturn();

        Object state = result.getRequest().getSession().getAttribute("oauth_state_google");
        assertThat(state).isNotNull();
        assertThat(result.getResponse().getRedirectedUrl()).contains("state=" + state.toString());
    }

    @Test
    public void autorizarGithubRedirigeAProveedor() throws Exception {
        this.mockMvc.perform(get("/oauth2/authorization/github"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("https://github.com/login/oauth/authorize")))
                .andExpect(header().string("Location", containsString("client_id=github-client-id")));
    }

    @Test
    public void autorizarProveedorNoSoportadoRedirigeALogin() throws Exception {
        this.mockMvc.perform(get("/oauth2/authorization/apple"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("no soportado")));
    }

    @Test
    public void callbackCanceladoMuestraMensajeYNoIniciaSesion() throws Exception {
        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String state = (String) auth.getRequest().getSession().getAttribute("oauth_state_google");

        this.mockMvc.perform(get("/login/oauth2/code/google")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("error", "access_denied")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("cancelado")));

        verify(managerUserSession, never()).logearUsuario(anyLong());
        assertThat(usuarioRepository.findAll()).isEmpty();
    }

    @Test
    public void callbackConStateInvalidoRedirigeALogin() throws Exception {
        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        this.mockMvc.perform(get("/login/oauth2/code/google")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("code", "abc")
                        .param("state", "malo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("no es válida")));

        verify(managerUserSession, never()).logearUsuario(anyLong());
    }

    @Test
    public void callbackGoogleCreaUsuarioYLogea() throws Exception {
        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String state = (String) auth.getRequest().getSession().getAttribute("oauth_state_google");

        mockGoogleIntercambio("sub-google-1", "google@ua", "Google User", true);

        MvcResult callback = this.mockMvc.perform(get("/login/oauth2/code/google")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("code", "code-google")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        Usuario usuario = usuarioRepository.findByEmail("google@ua").orElse(null);
        assertThat(usuario).isNotNull();
        assertThat(usuario.getNombre()).isEqualTo("Google User");
        assertThat(usuario.isConfirmado()).isTrue();
        assertThat(callback.getResponse().getRedirectedUrl()).isEqualTo("/usuarios/" + usuario.getId() + "/tareas");

        verify(managerUserSession).logearUsuario(usuario.getId());
        assertThat(cuentaExternaRepository.findByProviderAndProviderUserId("google", "sub-google-1")).isPresent();
    }

    @Test
    public void callbackGoogleVinculaCuentaExistentePorEmail() throws Exception {
        Usuario existente = new Usuario("existe@ua");
        existente.setNombre("Existente");
        existente.setPassword("123");
        existente.setConfirmado(false);
        existente = usuarioRepository.save(existente);

        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String state = (String) auth.getRequest().getSession().getAttribute("oauth_state_google");

        mockGoogleIntercambio("sub-google-2", "existe@ua", "Existente Google", true);

        this.mockMvc.perform(get("/login/oauth2/code/google")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("code", "code-google-2")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + existente.getId() + "/tareas"));

        List<Usuario> usuarios = (List<Usuario>) usuarioRepository.findAll();
        assertThat(usuarios).hasSize(1);
        assertThat(usuarios.get(0).isConfirmado()).isTrue();
        assertThat(cuentaExternaRepository.findByProviderAndProviderUserId("google", "sub-google-2")).isPresent();
        verify(managerUserSession).logearUsuario(existente.getId());
    }

    @Test
    public void callbackGithubCreaUsuarioYLogea() throws Exception {
        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/github"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String state = (String) auth.getRequest().getSession().getAttribute("oauth_state_github");

        mockGithubIntercambio("12345", "octocat", "Octo Cat", "octo@ua");

        MvcResult callback = this.mockMvc.perform(get("/login/oauth2/code/github")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("code", "code-gh")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        Usuario usuario = usuarioRepository.findByEmail("octo@ua").orElse(null);
        assertThat(usuario).isNotNull();
        assertThat(usuario.getNombre()).isEqualTo("Octo Cat");
        assertThat(usuario.isConfirmado()).isTrue();
        assertThat(callback.getResponse().getRedirectedUrl()).isEqualTo("/usuarios/" + usuario.getId() + "/tareas");

        verify(managerUserSession).logearUsuario(usuario.getId());
        assertThat(cuentaExternaRepository.findByProviderAndProviderUserId("github", "12345")).isPresent();
    }

    @Test
    public void callbackGithubSinEmailVerificadoMuestraError() throws Exception {
        MvcResult auth = this.mockMvc.perform(get("/oauth2/authorization/github"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String state = (String) auth.getRequest().getSession().getAttribute("oauth_state_github");

        mockGithubIntercambioSinEmail("999", "noemail");

        this.mockMvc.perform(get("/login/oauth2/code/github")
                        .session((MockHttpSession) auth.getRequest().getSession())
                        .param("code", "code-gh-2")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("correo verificado")));

        verify(managerUserSession, never()).logearUsuario(anyLong());
        assertThat(usuarioRepository.findAll()).isEmpty();
    }

    private void mockGoogleIntercambio(String sub, String email, String nombre, boolean emailVerificado) {
        Map<String, Object> token = new HashMap<>();
        token.put("access_token", "google-token");

        Map<String, Object> perfil = new HashMap<>();
        perfil.put("sub", sub);
        perfil.put("email", email);
        perfil.put("name", nombre);
        perfil.put("email_verified", emailVerificado);
        perfil.put("picture", "https://example.com/avatar.png");

        when(restTemplate.exchange(
                eq("https://oauth2.googleapis.com/token"),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(token));

        when(restTemplate.exchange(
                eq("https://openidconnect.googleapis.com/v1/userinfo"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(perfil));
    }

    private void mockGithubIntercambio(String id, String login, String nombre, String email) {
        Map<String, Object> token = new HashMap<>();
        token.put("access_token", "github-token");

        Map<String, Object> perfil = new HashMap<>();
        perfil.put("id", id);
        perfil.put("login", login);
        perfil.put("name", nombre);
        perfil.put("email", email);
        perfil.put("avatar_url", "https://example.com/gh.png");

        when(restTemplate.exchange(
                eq("https://github.com/login/oauth/access_token"),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(token));

        when(restTemplate.exchange(
                eq("https://api.github.com/user"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(perfil));
    }

    private void mockGithubIntercambioSinEmail(String id, String login) {
        Map<String, Object> token = new HashMap<>();
        token.put("access_token", "github-token");

        Map<String, Object> perfil = new HashMap<>();
        perfil.put("id", id);
        perfil.put("login", login);
        perfil.put("name", null);
        perfil.put("email", null);

        when(restTemplate.exchange(
                eq("https://github.com/login/oauth/access_token"),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(token));

        when(restTemplate.exchange(
                eq("https://api.github.com/user"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(perfil));

        when(restTemplate.exchange(
                eq("https://api.github.com/user/emails"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(java.util.Collections.emptyList()));
    }
}
