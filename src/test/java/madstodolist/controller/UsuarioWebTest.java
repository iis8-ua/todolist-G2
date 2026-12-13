package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.service.UsuarioService;
import madstodolist.service.UsuarioServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.util.*;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
//
// A diferencia de los tests web de tarea, donde usábamos los datos
// de prueba de la base de datos, aquí vamos a practicar otro enfoque:
// moquear el usuarioService.
public class UsuarioWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    ManagerUserSession managerUserSession;

    // Moqueamos el usuarioService.
    // En los tests deberemos proporcionar el valor devuelto por las llamadas
    // a los métodos de usuarioService que se van a ejecutar cuando se realicen
    // las peticiones a los endpoint.
    @MockBean
    private UsuarioService usuarioService;

    @Test
    public void servicioLoginUsuarioOK() throws Exception {
        // GIVEN
        // Moqueamos la llamada a usuarioService.login para que
        // devuelva un LOGIN_OK y la llamada a usuarioServicie.findByEmail
        // para que devuelva un usuario determinado.

        UsuarioData anaGarcia = new UsuarioData();
        anaGarcia.setNombre("Ana García");
        anaGarcia.setId(1L);

        when(usuarioService.login("ana.garcia@gmail.com", "12345678"))
                .thenReturn(UsuarioService.LoginStatus.LOGIN_OK);
        when(usuarioService.findByEmail("ana.garcia@gmail.com"))
                .thenReturn(anaGarcia);

        // WHEN, THEN
        // Realizamos una petición POST al login pasando los datos
        // esperados en el mock, la petición devolverá una redirección a la
        // URL con las tareas del usuario

        this.mockMvc.perform(post("/login")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/1/tareas"));
    }

    @Test
    public void servicioLoginUsuarioNoConfirmado() throws Exception {
        when(usuarioService.login("ana.garcia@gmail.com", "12345678"))
                .thenReturn(UsuarioService.LoginStatus.USER_NOT_CONFIRMED);

        this.mockMvc.perform(post("/login")
                        .param("eMail", "ana.garcia@gmail.com")
                        .param("password", "12345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Debes confirmar tu correo")))
                .andExpect(content().string(containsString("Reenviar correo de confirmaci")));
    }

    @Test
    public void servicioRegistroUsuarioMuestraMensajeConfirmacion() throws Exception {
        when(usuarioService.existeAdministrador()).thenReturn(false);
        when(usuarioService.findByEmail("nuevo@ua")).thenReturn(null);

        this.mockMvc.perform(post("/registro")
                        .param("eMail", "nuevo@ua")
                        .param("password", "1234")
                        .param("nombre", "Nuevo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("mensaje",
                        containsString("correo de confirmación")));
    }

    @Test
    public void confirmarCuentaValidaRedirigeALoginConMensaje() throws Exception {
        when(usuarioService.confirmarCuenta("tok-ok"))
                .thenReturn(new UsuarioService.ConfirmResult(UsuarioService.ConfirmStatus.OK, "a@ua"));

        this.mockMvc.perform(get("/confirmar").param("token", "tok-ok"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("mensaje", containsString("confirmada correctamente")));
    }

    @Test
    public void confirmarCuentaCaducadaMuestraErrorYReenviar() throws Exception {
        when(usuarioService.confirmarCuenta("tok-exp"))
                .thenReturn(new UsuarioService.ConfirmResult(UsuarioService.ConfirmStatus.EXPIRED, "a@ua"));

        this.mockMvc.perform(get("/confirmar").param("token", "tok-exp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("caducado")))
                .andExpect(flash().attribute("mostrarReenviarConfirmacion", true))
                .andExpect(flash().attribute("emailConfirmacion", "a@ua"));
    }

    @Test
    public void confirmarCuentaInvalidaMuestraError() throws Exception {
        when(usuarioService.confirmarCuenta("tok-bad"))
                .thenReturn(new UsuarioService.ConfirmResult(UsuarioService.ConfirmStatus.INVALID, null));

        this.mockMvc.perform(get("/confirmar").param("token", "tok-bad"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", containsString("no es válido")));
    }

    @Test
    public void reenviarConfirmacionEnviaCorreo() throws Exception {
        this.mockMvc.perform(post("/confirmar/reenviar").param("email", "a@ua"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("mensaje", containsString("nuevo correo de confirmación")));
    }


    @Test
    public void servicioLoginUsuarioNotFound() throws Exception {
        // GIVEN
        // Moqueamos el método usuarioService.login para que devuelva
        // USER_NOT_FOUND
        when(usuarioService.login("pepito.perez@gmail.com", "12345678"))
                .thenReturn(UsuarioService.LoginStatus.USER_NOT_FOUND);

        // WHEN, THEN
        // Realizamos una petición POST con los datos del usuario mockeado y
        // se debe devolver una página que contenga el mensaja "No existe usuario"
        this.mockMvc.perform(post("/login")
                        .param("eMail","pepito.perez@gmail.com")
                        .param("password","12345678"))
                .andExpect(content().string(containsString("No existe usuario")));
    }

    @Test
    public void servicioLoginUsuarioErrorPassword() throws Exception {
        // GIVEN
        // Moqueamos el método usuarioService.login para que devuelva
        // ERROR_PASSWORD
        when(usuarioService.login("ana.garcia@gmail.com", "000"))
                .thenReturn(UsuarioService.LoginStatus.ERROR_PASSWORD);

        // WHEN, THEN
        // Realizamos una petición POST con los datos del usuario mockeado y
        // se debe devolver una página que contenga el mensaja "Contraseña incorrecta"
        this.mockMvc.perform(post("/login")
                        .param("eMail","ana.garcia@gmail.com")
                        .param("password","000"))
                .andExpect(content().string(containsString("Contraseña incorrecta")));
    }

    @Test
    public void getRegistradosMuestraUsuarios() throws Exception {
        //arrange
        UsuarioData usuarioLogueado = new UsuarioData();
        usuarioLogueado.setId(1L);
        usuarioLogueado.setNombre("Administrador");

        when(usuarioService.findById(1L)).thenReturn(usuarioLogueado);
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);

        when(usuarioService.todosUsuarios()).thenReturn(
                Arrays.asList(
                        new UsuarioData()
                )
        );

        //act y assert
        mockMvc.perform(get("/registrados"))
                .andExpect(status().isOk());
    }

    @Test
    public void getRegistradosMuestraEnlacesDescripcion() throws Exception {
        //arrange

        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");

        when(usuarioService.findById(1L)).thenReturn(usuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);
        when(usuarioService.todosUsuarios())
                .thenReturn(Collections.singletonList(usuario));

        //act y assert
        this.mockMvc.perform(get("/registrados"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("/registrados/1")
                ));
    }

    @Test
    public void getDescripcionUsuarioMuestraDatos() throws Exception {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);
        when(usuarioService.findById(1L))
                .thenReturn(usuario);

        //act y assert
        this.mockMvc.perform(get("/registrados/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("1"),
                        containsString("user@ua"),
                        containsString("Usuario Ejemplo")
                )));
    }

    @Test
    public void getDescripcionUsuarioNoExistenteRedirigeARegistrados() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);

        when(usuarioService.findById(999L)).thenReturn(null);

        //act y assert
        this.mockMvc.perform(get("/registrados/999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/registrados"));
    }

    @Test
    public void getDescripcionUsuarioNoMuestraPassword() throws Exception {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");
        usuario.setPassword("123456");

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        //act y assert
        this.mockMvc.perform(get("/registrados/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("user@ua"),
                        containsString("Usuario Ejemplo")
                )))
                .andExpect(content().string(
                        not(containsString("123456"))
                ));
    }

    @Test
    public void getRegistroMuestraCheckboxAdministrador() throws Exception {
        //arrange
        when(usuarioService.existeAdministrador()).thenReturn(false);

        //act y assert
        mockMvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrarse como administrador")))
                .andExpect(content().string(containsString("id=\"administrador\"")));
    }

    @Test
    public void getRegistroNoMuestraCheckboxSiExisteAdministrador() throws Exception {
        //arrange
        when(usuarioService.existeAdministrador()).thenReturn(true);

        //act y assert
        mockMvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Registrarse como administrador"))))
                .andExpect(content().string(not(containsString("id=\"administrador\""))));
    }

    @Test
    public void servicioLoginAdministradorRedirigeARegistrados() throws Exception {
        //arrange
        UsuarioData administrador = new UsuarioData();
        administrador.setId(1L);
        administrador.setEmail("admin@ua");
        administrador.setNombre("Administrador");
        administrador.setAdministrador(true);

        when(usuarioService.login("admin@ua", "1234"))
                .thenReturn(UsuarioService.LoginStatus.LOGIN_OK);

        when(usuarioService.findByEmail("admin@ua"))
                .thenReturn(administrador);

        //act y assert
        mockMvc.perform(post("/login")
                        .param("eMail", "admin@ua")
                        .param("password", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/registrados"));
    }

    @Test
    public void administradorPuedeAccederAListaUsuarios() throws Exception {
        //arrange
        UsuarioData administrador = new UsuarioData();
        administrador.setId(1L);
        administrador.setNombre("Administrador");

        when(usuarioService.findById(1L)).thenReturn(administrador);
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);
        when(usuarioService.todosUsuarios()).thenReturn(new ArrayList<>());

        //act y assert
        mockMvc.perform(get("/registrados"))
                .andExpect(status().isOk());
    }

    @Test
    public void usuarioNoAdministradorNoPuedeAccederAListaUsuarios() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(false);

        //act y assert
        mockMvc.perform(get("/registrados"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void usuarioNoAdministradorNoPuedeAccederADescripcion() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(false);

        //act y assert
        mockMvc.perform(get("/registrados/2"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void administradorPuedeAccederADescripcion() throws Exception {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setId(2L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");

        UsuarioData administrador = new UsuarioData();
        administrador.setId(1L);
        administrador.setNombre("Administrador");

        when(usuarioService.findById(1L)).thenReturn(administrador);
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);
        when(usuarioService.findById(2L)).thenReturn(usuario);

        //act y assert
        mockMvc.perform(get("/registrados/2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("user@ua")));
    }

    @Test
    public void administradorPuedeBloquearUsuario() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);

        //act y assert
        mockMvc.perform(post("/registrados/2/bloqueo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/registrados"));
    }

    @Test
    public void administradorPuedeHabilitarUsuario() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.esAdministrador(1L)).thenReturn(true);

        //act y assert
        mockMvc.perform(post("/registrados/2/bloqueo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/registrados"));
    }

    @Test
    public void usuarioNormalNoPuedeBloquearUsuario() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(2L);
        when(usuarioService.esAdministrador(2L)).thenReturn(false);

        //act y assert
        mockMvc.perform(post("/registrados/3/bloqueo"))
                .andExpect(status().isForbidden())
                .andExpect(result ->
                        assertThat(
                                result.getResolvedException().getMessage(),
                                containsString("No tienes permisos suficientes")
                        )
                );
    }

    @Test
    public void usuarioNoLogueadoNoPuedeBloquearUsuario() throws Exception {
        //arrange
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        //act y assert
        mockMvc.perform(post("/registrados/2/bloqueo"))
                .andExpect(status().isForbidden())
                .andExpect(result ->
                        assertThat(
                                result.getResolvedException().getMessage(),
                                containsString("No tienes permisos suficientes")
                        )
                );
    }

    @Test
    public void servicioLoginUsuarioBloqueado() throws Exception {
        //arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setId(2L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");
        usuario.setBloqueado(true);

        when(usuarioService.login("user@ua", "1234"))
                .thenReturn(UsuarioService.LoginStatus.USER_BLOCKED);

        //act y assert
        mockMvc.perform(post("/login")
                        .param("eMail", "user@ua")
                        .param("password", "1234"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("El acceso de este usuario está bloqueado")
                ));
    }

    @Test
    public void servicioLoginUsuarioHabilitado() throws Exception {
        //Arrange
        UsuarioData usuario = new UsuarioData();
        usuario.setId(2L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");
        usuario.setBloqueado(false);

        when(usuarioService.login("user@ua", "1234"))
                .thenReturn(UsuarioService.LoginStatus.LOGIN_OK);

        when(usuarioService.findByEmail("user@ua"))
                .thenReturn(usuario);

        //act y assert
        mockMvc.perform(post("/login")
                        .param("eMail", "user@ua")
                        .param("password", "1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/2/tareas"));
    }

    @Test
    public void getCuentaMuestraDatosDelUsuario() throws Exception {
        // GIVEN
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");
        usuario.setPassword("secreto");
        usuario.setFechaNacimiento(new GregorianCalendar(1990, Calendar.MARCH, 15).getTime());

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        // WHEN, THEN
        mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("user@ua"),
                        containsString("Usuario Ejemplo"),
                        containsString("<span id=\"fechaNacimiento\">15/03/1990</span>")
                )))
                .andExpect(content().string(not(containsString("secreto"))))
                .andExpect(content().string(containsString("/usuarios/1/tareas")));
    }

    //para cuando no ha hecho login el usuario
    @Test
    public void usuarioNoLogueadoNoPuedeVerCuenta() throws Exception {
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        mockMvc.perform(get("/cuenta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    //para cuando no se encuentra al usuario
    @Test
    public void usuarioLogueadoNoEncontrado() throws Exception {
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(null);

        mockMvc.perform(get("/cuenta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void getEditarPerfilMuestraDatosPrecargadosYCancelar() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario Ejemplo");
        usuario.setFechaNacimiento(new GregorianCalendar(1990, Calendar.MARCH, 15).getTime());

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        mockMvc.perform(get("/cuenta/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Editar perfil"),
                        containsString("value=\"user@ua\""),
                        containsString("value=\"Usuario Ejemplo\""),
                        containsString("value=\"15-03-1990\""),
                        containsString("href=\"/cuenta\"")
                )));
    }

    @Test
    public void usuarioNoLogueadoNoPuedeEditarPerfil() throws Exception {
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        mockMvc.perform(get("/cuenta/editar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(post("/cuenta/editar")
                        .param("email", "nuevo@ua")
                        .param("nombre", "Nuevo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void postEditarPerfilValidoRedirigeACuenta() throws Exception {
        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(new UsuarioData());

        mockMvc.perform(post("/cuenta/editar")
                        .param("id", "2")
                        .param("email", "nuevo@ua")
                        .param("nombre", "Nuevo Nombre")
                        .param("fechaNacimiento", "20-06-1995"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"))
                .andExpect(flash().attribute("mensaje", "Perfil actualizado correctamente"));
    }

    @Test
    public void postEditarPerfilEmailInvalidoMuestraFormulario() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setNombre("Usuario");

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        mockMvc.perform(post("/cuenta/editar")
                        .param("email", "correo-invalido")
                        .param("nombre", "Nombre introducido"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("El formato del correo debe ser usuario@dominio"),
                        containsString("value=\"correo-invalido\""),
                        containsString("value=\"Nombre introducido\"")
                )));
    }

    @Test
    public void cuentaMuestraBotonCambiarPassword() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setEmail("user@ua");
        usuario.setNombre("Usuario");

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(view().name("cuenta"))
                .andExpect(content().string(allOf(
                        containsString("Cambiar contraseña"),
                        containsString("href=\"/cuenta/password\""))));
    }

    @Test
    public void formCambiarPasswordMuestraCampos() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(get("/cuenta/password"))
                .andExpect(status().isOk())
                .andExpect(view().name("formCambiarPassword"))
                .andExpect(content().string(allOf(
                        containsString("name=\"passwordActual\""),
                        containsString("name=\"passwordNueva\""),
                        containsString("name=\"passwordRepetida\""),
                        containsString("type=\"password\""))));
    }

    @Test
    public void cambiarPasswordCorrectamente() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/password")
                        .param("passwordActual", "123")
                        .param("passwordNueva", "nueva123")
                        .param("passwordRepetida", "nueva123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"))
                .andExpect(flash().attribute("mensaje", "Contraseña cambiada correctamente"));

        verify(usuarioService).cambiaPassword(1L, "123", "nueva123");
    }

    @Test
    public void cambiarPasswordConActualIncorrectaMuestraError() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);
        doThrow(new UsuarioServiceException("La contraseña actual no es correcta"))
                .when(usuarioService).cambiaPassword(1L, "incorrecta", "nueva123");

        this.mockMvc.perform(post("/cuenta/password")
                        .param("passwordActual", "incorrecta")
                        .param("passwordNueva", "nueva123")
                        .param("passwordRepetida", "nueva123"))
                .andExpect(status().isOk())
                .andExpect(view().name("formCambiarPassword"))
                .andExpect(content().string(containsString("La contraseña actual no es correcta")));
    }

    @Test
    public void cambiarPasswordNoCoincidenMuestraError() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/password")
                        .param("passwordActual", "123")
                        .param("passwordNueva", "nueva123")
                        .param("passwordRepetida", "otra123"))
                .andExpect(status().isOk())
                .andExpect(view().name("formCambiarPassword"))
                .andExpect(content().string(containsString("no coinciden")));

        verify(usuarioService, never()).cambiaPassword(anyLong(), anyString(), anyString());
    }

    @Test
    public void cambiarPasswordCortaMuestraError() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/password")
                        .param("passwordActual", "123")
                        .param("passwordNueva", "123")
                        .param("passwordRepetida", "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("formCambiarPassword"))
                .andExpect(content().string(containsString("al menos 6")));
    }

    @Test
    public void cambiarPasswordSinSesionRedirigeAlLogin() throws Exception {
        when(managerUserSession.usuarioLogeado()).thenReturn(null);

        this.mockMvc.perform(get("/cuenta/password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void cambiarPasswordSoloAfectaAlUsuarioLogueado() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/password")
                        .param("passwordActual", "123")
                        .param("passwordNueva", "nueva123")
                        .param("passwordRepetida", "nueva123")
                        .param("idUsuario", "2"))
                .andExpect(status().is3xxRedirection());

        verify(usuarioService).cambiaPassword(1L, "123", "nueva123");
        verify(usuarioService, never()).cambiaPassword(2L, "123", "nueva123");
    }

    @Test
    public void getCuentaHorarioMuestraFormulario() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);
        usuario.setHoraInicioJornada(LocalTime.of(9, 0));
        usuario.setHoraFinJornada(LocalTime.of(18, 0));

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(get("/cuenta/horario"))
                .andExpect(status().isOk())
                .andExpect(view().name("formHorario"))
                .andExpect(model().attributeExists("horarioData"))
                .andExpect(content().string(allOf(
                        containsString("Horario"),
                        containsString("09:00"),
                        containsString("18:00")
                )));
    }

    @Test
    public void postCuentaHorarioGuardaYRedirige() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/horario")
                        .param("horaInicioJornada", "09:00")
                        .param("horaFinJornada", "18:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta/horario"));

        verify(usuarioService).actualizarHorario(1L, LocalTime.of(9, 0), LocalTime.of(18, 0));
    }

    @Test
    public void postCuentaHorarioInvalidoMuestraError() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(1L);

        when(managerUserSession.usuarioLogeado()).thenReturn(1L);
        when(usuarioService.findById(1L)).thenReturn(usuario);

        this.mockMvc.perform(post("/cuenta/horario")
                        .param("horaInicioJornada", "22:00")
                        .param("horaFinJornada", "08:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("formHorario"))
                .andExpect(content().string(containsString("anterior")));

        verify(usuarioService, never()).actualizarHorario(anyLong(), any(), any());
    }
}
