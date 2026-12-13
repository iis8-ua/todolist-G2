package madstodolist.service;

import madstodolist.dto.PropuestaReajuste;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ReajustePlanificadorServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ReajustePlanificadorService reajustePlanificadorService;

    private Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    private TareaData nuevaTareaPlanificada(Long usuarioId, String titulo, int duracion,
            int hora, int minuto) {
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, titulo, null, null, duracion);
        tareaService.planificarTarea(tarea.getId(),
                fechaHora(2026, 12, 10, hora, minuto));
        return tareaService.findById(tarea.getId());
    }

    private Date fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDateTime.of(anio, mes, dia, hora, minuto)
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    private LocalDateTime toLocalDateTime(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    @Test
    public void calcularReajusteRecolocaTareasYMarcaLasQueNoCaben() {
        Long usuarioId = addUsuarioBD();
        nuevaTareaPlanificada(usuarioId, "T1", 60, 11, 0);
        nuevaTareaPlanificada(usuarioId, "T2", 60, 13, 0);
        nuevaTareaPlanificada(usuarioId, "T3", 600, 14, 0);
        nuevaTareaPlanificada(usuarioId, "T4", 30, 15, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.calcularReajuste(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 10, 12, 0));

        assertThat(propuestas).hasSize(4);
        assertThat(propuestas.get(0).getTarea().getTitulo()).isEqualTo("T1");
        assertThat(propuestas.get(0).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(0).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 12, 5));

        assertThat(propuestas.get(1).getTarea().getTitulo()).isEqualTo("T2");
        assertThat(toLocalDateTime(propuestas.get(1).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 13, 10));

        assertThat(propuestas.get(2).getTarea().getTitulo()).isEqualTo("T3");
        assertThat(propuestas.get(2).isNoCabe()).isTrue();
        assertThat(toLocalDateTime(propuestas.get(2).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 11, 14, 0));

        assertThat(propuestas.get(3).getTarea().getTitulo()).isEqualTo("T4");
        assertThat(propuestas.get(3).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(3).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 15, 0));
    }

    @Test
    public void aplicarReajusteGuardaNuevasHorasYManana() {
        Long usuarioId = addUsuarioBD();
        TareaData t1 = nuevaTareaPlanificada(usuarioId, "T1", 60, 11, 0);
        TareaData t2 = nuevaTareaPlanificada(usuarioId, "T2", 60, 13, 0);
        TareaData t3 = nuevaTareaPlanificada(usuarioId, "T3", 600, 14, 0);
        TareaData t4 = nuevaTareaPlanificada(usuarioId, "T4", 30, 15, 0);

        reajustePlanificadorService.aplicarReajuste(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 10, 12, 0));

        assertThat(toLocalDateTime(tareaService.findById(t1.getId()).getFechaPlanificada()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 12, 5));
        assertThat(toLocalDateTime(tareaService.findById(t2.getId()).getFechaPlanificada()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 13, 10));
        assertThat(toLocalDateTime(tareaService.findById(t3.getId()).getFechaPlanificada()))
                .isEqualTo(LocalDateTime.of(2026, 12, 11, 14, 0));
        assertThat(toLocalDateTime(tareaService.findById(t4.getId()).getFechaPlanificada()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 15, 0));
    }

    @Test
    public void reprogramarPendientesDeUnDiaPasadoUsaElPrimerHuecoValido() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));
        nuevaTareaPlanificada(usuarioId, "Tarea", 60, 17, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.reprogramarPendientes(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 11, 10, 0));

        assertThat(propuestas).hasSize(1);
        assertThat(propuestas.get(0).getTarea().getTitulo()).isEqualTo("Tarea");
        assertThat(propuestas.get(0).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(0).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 11, 10, 5));
    }

    @Test
    public void reprogramarPendientesPasaAlDiaSiguienteSiHoyNoCabe() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));
        nuevaTareaPlanificada(usuarioId, "Tarea", 60, 17, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.reprogramarPendientes(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 11, 17, 0));

        assertThat(propuestas).hasSize(1);
        assertThat(propuestas.get(0).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(0).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 12, 9, 0));
    }

    @Test
    public void reprogramarPendientesEvitaLasTareasYaPlanificadasEnElDestino() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));

        TareaData existente = tareaService.nuevaTareaUsuario(usuarioId, "Existente", null, null, 120);
        tareaService.planificarTarea(existente.getId(), fechaHora(2026, 12, 11, 9, 0));
        nuevaTareaPlanificada(usuarioId, "Tarea", 60, 17, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.reprogramarPendientes(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 11, 9, 0));

        assertThat(propuestas).hasSize(1);
        assertThat(propuestas.get(0).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(0).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 11, 11, 5));
    }

    @Test
    public void reprogramarPendientesMarcaSinHuecoSiLaTareaNoCabeEnLaJornada() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(17, 30));
        nuevaTareaPlanificada(usuarioId, "Tarea imposible", 1440, 17, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.reprogramarPendientes(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 11, 10, 0));

        assertThat(propuestas).hasSize(1);
        assertThat(propuestas.get(0).isSinHueco()).isTrue();
        assertThat(propuestas.get(0).getNuevaFecha()).isNull();
    }

    @Test
    public void reprogramarPendientesMarcaSinHuecoSiNoEncuentraDiaLibre() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(10, 0));

        LocalDate dia = LocalDate.of(2026, 12, 11);
        for (int i = 0; i < 31; i++) {
            TareaData ocupada = tareaService.nuevaTareaUsuario(
                    usuarioId, "Ocupada " + i, null, null, 60);
            tareaService.planificarTarea(ocupada.getId(),
                    fechaHora(dia.getYear(), dia.getMonthValue(), dia.getDayOfMonth(), 9, 0));
            dia = dia.plusDays(1);
        }
        nuevaTareaPlanificada(usuarioId, "Tarea", 30, 17, 0);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.reprogramarPendientes(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 11, 8, 0));

        assertThat(propuestas).hasSize(1);
        assertThat(propuestas.get(0).isSinHueco()).isTrue();
        assertThat(propuestas.get(0).getNuevaFecha()).isNull();
    }

    @Test
    public void calcularReajusteRespetaElHorarioDelUsuario() {
        Long usuarioId = addUsuarioBD();
        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(18, 0));
        nuevaTareaPlanificada(usuarioId, "Antes", 60, 7, 0);
        nuevaTareaPlanificada(usuarioId, "Fin", 60, 17, 30);

        List<PropuestaReajuste> propuestas = reajustePlanificadorService.calcularReajuste(
                usuarioId, LocalDate.of(2026, 12, 10), LocalDateTime.of(2026, 12, 10, 6, 0));

        assertThat(propuestas).hasSize(2);
        assertThat(propuestas.get(0).getTarea().getTitulo()).isEqualTo("Antes");
        assertThat(propuestas.get(0).isNoCabe()).isFalse();
        assertThat(toLocalDateTime(propuestas.get(0).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 10, 9, 0));

        assertThat(propuestas.get(1).getTarea().getTitulo()).isEqualTo("Fin");
        assertThat(propuestas.get(1).isNoCabe()).isTrue();
        assertThat(toLocalDateTime(propuestas.get(1).getNuevaFecha()))
                .isEqualTo(LocalDateTime.of(2026, 12, 11, 17, 30));
    }
}
