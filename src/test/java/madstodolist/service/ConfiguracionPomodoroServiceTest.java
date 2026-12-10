package madstodolist.service;

import madstodolist.dto.ConfiguracionPomodoroData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ConfiguracionPomodoroServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ConfiguracionPomodoroService configuracionPomodoroService;

    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void configuracionSinGuardarDevuelveValoresPorDefecto() {
        Long usuarioId = addUsuarioBD();

        ConfiguracionPomodoroData configuracion = configuracionPomodoroService.obtenerConfiguracion(usuarioId);

        assertThat(configuracion.getMinutosTrabajo()).isEqualTo(25);
        assertThat(configuracion.getMinutosDescanso()).isEqualTo(5);
        assertThat(configuracion.getMinutosDescansoLargo()).isEqualTo(15);
        assertThat(configuracion.getPomodorosHastaDescansoLargo()).isEqualTo(4);
    }

    @Test
    public void guardarConfiguracionPersisteLosCuatroValores() {
        Long usuarioId = addUsuarioBD();

        ConfiguracionPomodoroData guardada = configuracionPomodoroService.guardarConfiguracion(
                usuarioId, 40, 10, 20, 3);

        assertThat(guardada.getMinutosTrabajo()).isEqualTo(40);
        assertThat(guardada.getMinutosDescanso()).isEqualTo(10);
        assertThat(guardada.getMinutosDescansoLargo()).isEqualTo(20);
        assertThat(guardada.getPomodorosHastaDescansoLargo()).isEqualTo(3);

        ConfiguracionPomodoroData recargada = configuracionPomodoroService.obtenerConfiguracion(usuarioId);
        assertThat(recargada.getMinutosTrabajo()).isEqualTo(40);
        assertThat(recargada.getMinutosDescanso()).isEqualTo(10);
        assertThat(recargada.getMinutosDescansoLargo()).isEqualTo(20);
        assertThat(recargada.getPomodorosHastaDescansoLargo()).isEqualTo(3);
    }
}
