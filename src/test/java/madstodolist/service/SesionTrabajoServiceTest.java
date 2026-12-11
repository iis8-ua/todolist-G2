package madstodolist.service;

import madstodolist.dto.HistorialData;
import madstodolist.dto.SesionTrabajoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.TipoHistorial;
import madstodolist.model.TipoSesion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class SesionTrabajoServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    SesionTrabajoService sesionTrabajoService;

    @Autowired
    HistorialService historialService;

    private Map<String, Long> addUsuarioTareaBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Lavar coche");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioNuevo.getId());
        ids.put("tareaId", tarea.getId());
        return ids;
    }

    private Date fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDate.of(anio, mes, dia)
                .atTime(hora, minuto)
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    @Test
    public void registrarSesionGuardaTareaUsuarioInicioFinDuracionYTipo() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        Date inicio = fechaHora(2026, 12, 9, 10, 0);
        Date fin = fechaHora(2026, 12, 9, 11, 30);

        SesionTrabajoData sesion = sesionTrabajoService.registrarSesion(
                tareaId, usuarioId, inicio, fin, TipoSesion.POMODORO);

        assertThat(sesion.getId()).isNotNull();
        assertThat(sesion.getTareaId()).isEqualTo(tareaId);
        assertThat(sesion.getUsuarioId()).isEqualTo(usuarioId);
        assertThat(sesion.getInicio()).isEqualTo(inicio);
        assertThat(sesion.getFin()).isEqualTo(fin);
        assertThat(sesion.getDuracionMinutos()).isEqualTo(90);
        assertThat(sesion.getTipo()).isEqualTo(TipoSesion.POMODORO);
    }

    @Test
    public void tiempoRealTareaSumaSesiones() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 10, 30), TipoSesion.POMODORO);
        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 11, 0), fechaHora(2026, 12, 9, 11, 45), TipoSesion.TIEMPO_ESTIMADO);

        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(75);
    }

    @Test
    public void tiempoRealDiaSumaSoloLasSesionesDelDiaYUsuario() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 9, 0), fechaHora(2026, 12, 9, 10, 0), TipoSesion.POMODORO);
        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 11, 0), fechaHora(2026, 12, 9, 11, 30), TipoSesion.POMODORO);
        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 10, 9, 0), fechaHora(2026, 12, 10, 10, 0), TipoSesion.POMODORO);

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        Long otroId = usuarioService.registrar(otro).getId();
        TareaData otraTarea = tareaService.nuevaTareaUsuario(otroId, "Otra tarea");
        sesionTrabajoService.registrarSesion(otraTarea.getId(), otroId,
                fechaHora(2026, 12, 9, 9, 0), fechaHora(2026, 12, 9, 10, 0), TipoSesion.POMODORO);

        assertThat(sesionTrabajoService.tiempoRealDia(usuarioId, LocalDate.of(2026, 12, 9))).isEqualTo(90);
    }

    @Test
    public void registrarSesionConDuracionRealNoCuentaElTiempoEnPausa() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        Date inicio = fechaHora(2026, 12, 9, 10, 0);
        Date fin = fechaHora(2026, 12, 9, 11, 0);

        SesionTrabajoData sesion = sesionTrabajoService.registrarSesion(
                tareaId, usuarioId, inicio, fin, TipoSesion.TIEMPO_ESTIMADO, 25);

        assertThat(sesion.getDuracionMinutos()).isEqualTo(25);
        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(25);
    }

    @Test
    public void registrarSesionDuplicadaNoSumaDosVeces() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        Date inicio = fechaHora(2026, 12, 9, 10, 0);
        Date fin = fechaHora(2026, 12, 9, 11, 30);

        SesionTrabajoData primera = sesionTrabajoService.registrarSesion(
                tareaId, usuarioId, inicio, fin, TipoSesion.POMODORO);
        SesionTrabajoData segunda = sesionTrabajoService.registrarSesion(
                tareaId, usuarioId, inicio, fin, TipoSesion.POMODORO);

        assertThat(segunda.getId()).isEqualTo(primera.getId());
        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(90);
    }

    @Test
    public void registrarSesionConMismoInicioYFinUsaLaDuracionReal() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        Date inicio = fechaHora(2026, 12, 9, 10, 0);
        Date fin = fechaHora(2026, 12, 9, 10, 0);

        SesionTrabajoData sesion = sesionTrabajoService.registrarSesion(
                tareaId, usuarioId, inicio, fin, TipoSesion.TIEMPO_ESTIMADO, 1);

        assertThat(sesion.getDuracionMinutos()).isEqualTo(1);
        assertThat(sesionTrabajoService.tiempoRealTarea(tareaId)).isEqualTo(1);
    }

    @Test
    public void registrarSesionRegistraEntradaEnHistorial() {
        Map<String, Long> ids = addUsuarioTareaBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 9, 10, 0), fechaHora(2026, 12, 9, 11, 30),
                TipoSesion.POMODORO);

        assertThat(historialService.historialTarea(tareaId))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.SESION_TRABAJO);
    }
}
