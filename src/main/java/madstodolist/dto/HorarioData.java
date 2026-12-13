package madstodolist.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalTime;

public class HorarioData implements Serializable {

    private static final long serialVersionUID = 1L;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicioJornada = LocalTime.of(8, 0);

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFinJornada = LocalTime.of(22, 0);

    public LocalTime getHoraInicioJornada() {
        return horaInicioJornada;
    }

    public void setHoraInicioJornada(LocalTime horaInicioJornada) {
        this.horaInicioJornada = horaInicioJornada;
    }

    public LocalTime getHoraFinJornada() {
        return horaFinJornada;
    }

    public void setHoraFinJornada(LocalTime horaFinJornada) {
        this.horaFinJornada = horaFinJornada;
    }
}
