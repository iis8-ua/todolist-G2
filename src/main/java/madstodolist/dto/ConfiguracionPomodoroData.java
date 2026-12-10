package madstodolist.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

public class ConfiguracionPomodoroData implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull
    @Min(1)
    @Max(120)
    private Integer minutosTrabajo = 25;

    @NotNull
    @Min(1)
    @Max(60)
    private Integer minutosDescanso = 5;

    @NotNull
    @Min(1)
    @Max(120)
    private Integer minutosDescansoLargo = 15;

    @NotNull
    @Min(1)
    @Max(12)
    private Integer pomodorosHastaDescansoLargo = 4;

    public Integer getMinutosTrabajo() {
        return minutosTrabajo;
    }

    public void setMinutosTrabajo(Integer minutosTrabajo) {
        this.minutosTrabajo = minutosTrabajo;
    }

    public Integer getMinutosDescanso() {
        return minutosDescanso;
    }

    public void setMinutosDescanso(Integer minutosDescanso) {
        this.minutosDescanso = minutosDescanso;
    }

    public Integer getMinutosDescansoLargo() {
        return minutosDescansoLargo;
    }

    public void setMinutosDescansoLargo(Integer minutosDescansoLargo) {
        this.minutosDescansoLargo = minutosDescansoLargo;
    }

    public Integer getPomodorosHastaDescansoLargo() {
        return pomodorosHastaDescansoLargo;
    }

    public void setPomodorosHastaDescansoLargo(Integer pomodorosHastaDescansoLargo) {
        this.pomodorosHastaDescansoLargo = pomodorosHastaDescansoLargo;
    }
}
