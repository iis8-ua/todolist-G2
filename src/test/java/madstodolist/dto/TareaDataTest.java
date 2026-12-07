package madstodolist.dto;

import madstodolist.model.Estado;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

public class TareaDataTest {

    private Date fecha(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDateTime.of(anio, mes, dia, hora, minuto)
                .atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    public void tareaConFechaPasadaYNoFinalizadaEstaVencida() {
        TareaData tarea = new TareaData();
        tarea.setFechaLimite(fecha(2020, 1, 1, 10, 0));
        tarea.setEstado(Estado.TODO);

        assertThat(tarea.isVencida()).isTrue();
    }

    @Test
    public void tareaConFechaPasadaYFinalizadaNoEstaVencida() {
        TareaData tarea = new TareaData();
        tarea.setFechaLimite(fecha(2020, 1, 1, 10, 0));
        tarea.setEstado(Estado.DONE);

        assertThat(tarea.isVencida()).isFalse();
    }

    @Test
    public void tareaConFechaFuturaNoEstaVencida() {
        TareaData tarea = new TareaData();
        tarea.setFechaLimite(fecha(2099, 12, 31, 23, 59));
        tarea.setEstado(Estado.TODO);

        assertThat(tarea.isVencida()).isFalse();
    }

    @Test
    public void tareaSinFechaNoEstaVencida() {
        TareaData tarea = new TareaData();
        tarea.setFechaLimite(null);
        tarea.setEstado(Estado.TODO);

        assertThat(tarea.isVencida()).isFalse();
    }
}
