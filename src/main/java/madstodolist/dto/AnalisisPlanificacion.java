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

    public String getTextoSolapamientos() {
        return solapamientos == 1 ? "1 solapamiento" : solapamientos + " solapamientos";
    }

    public String getTextoFueraHorario() {
        return tareasFueraHorario == 1
                ? "1 tarea fuera de horario"
                : tareasFueraHorario + " tareas fuera de horario";
    }
}
