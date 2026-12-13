package madstodolist.dto;

import java.io.Serializable;
import java.util.Objects;

public class ProgresoSubtareas implements Serializable {

    private static final long serialVersionUID = 1L;

    private int completadas;
    private int total;
    private int porcentaje;

    public ProgresoSubtareas() {
    }

    public ProgresoSubtareas(int completadas, int total, int porcentaje) {
        this.completadas = completadas;
        this.total = total;
        this.porcentaje = porcentaje;
    }

    public int getCompletadas() {
        return completadas;
    }

    public void setCompletadas(int completadas) {
        this.completadas = completadas;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getPorcentaje() {
        return porcentaje;
    }

    public void setPorcentaje(int porcentaje) {
        this.porcentaje = porcentaje;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof ProgresoSubtareas))
            return false;
        ProgresoSubtareas that = (ProgresoSubtareas) o;
        return completadas == that.completadas && total == that.total && porcentaje == that.porcentaje;
    }

    @Override
    public int hashCode() {
        return Objects.hash(completadas, total, porcentaje);
    }
}
