package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.ConfiguracionPomodoroData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.ConfiguracionPomodoroService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ConfiguracionPomodoroWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ConfiguracionPomodoroService configuracionPomodoroService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void getConfiguracionPomodoroMuestraFormulario() throws Exception {
        Long usuarioId = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/cuenta/pomodoro"))
                .andExpect(status().isOk())
                .andExpect(view().name("formConfiguracionPomodoro"))
                .andExpect(model().attributeExists("configuracion"))
                .andExpect(content().string(allOf(
                        containsString("Configuración Pomodoro"),
                        containsString("Minutos de trabajo"),
                        containsString("25")
                )));
    }

    @Test
    public void postConfiguracionPomodoroGuardaYRedirige() throws Exception {
        Long usuarioId = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/cuenta/pomodoro")
                        .param("minutosTrabajo", "40")
                        .param("minutosDescanso", "10")
                        .param("minutosDescansoLargo", "20")
                        .param("pomodorosHastaDescansoLargo", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta/pomodoro"));

        ConfiguracionPomodoroData configuracion =
                configuracionPomodoroService.obtenerConfiguracion(usuarioId);
        assertThat(configuracion.getMinutosTrabajo()).isEqualTo(40);
        assertThat(configuracion.getMinutosDescanso()).isEqualTo(10);
        assertThat(configuracion.getMinutosDescansoLargo()).isEqualTo(20);
        assertThat(configuracion.getPomodorosHastaDescansoLargo()).isEqualTo(3);
    }

    @Test
    public void postConfiguracionPomodoroInvalidaMuestraErrores() throws Exception {
        Long usuarioId = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/cuenta/pomodoro")
                        .param("minutosTrabajo", "0")
                        .param("minutosDescanso", "10")
                        .param("minutosDescansoLargo", "20")
                        .param("pomodorosHastaDescansoLargo", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("formConfiguracionPomodoro"))
                .andExpect(model().attributeHasFieldErrors("configuracion", "minutosTrabajo"));

        assertThat(configuracionPomodoroService.obtenerConfiguracion(usuarioId).getMinutosTrabajo())
                .isEqualTo(25);
    }

    @Test
    public void enlacesConfiguracionPomodoroVisibles() throws Exception {
        Long usuarioId = addUsuarioBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/cuenta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/cuenta/pomodoro\"")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/cuenta/pomodoro\"")));
    }
}
