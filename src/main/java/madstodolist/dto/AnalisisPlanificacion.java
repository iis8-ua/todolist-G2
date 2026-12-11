package madstodolist.dto;

public class AnalisisPlanificacion {

    private final int solapamientos;
    private final int tareasFueraHorario;

    public AnalisisPlanificacion(int solapamientos, int tareasFueraHorario) {
        this.solapamientos = solapamientos;
        this.tareasFueraHorario = tareasFueraHorario;
    }

    public int getSolapamientos() {
        return solapamientos;
    }

    public int getTareasFueraHorario() {
        return tareasFueraHorario;
    }

    public boolean isCabe() {
        return solapamientos == 0 && tareasFueraHorario == 0;
    }
}
