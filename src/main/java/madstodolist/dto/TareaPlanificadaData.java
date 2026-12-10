package madstodolist.dto;

public class TareaPlanificadaData {

    private final TareaData tarea;
    private final int tiempoRealMinutos;

    public TareaPlanificadaData(TareaData tarea, int tiempoRealMinutos) {
        this.tarea = tarea;
        this.tiempoRealMinutos = tiempoRealMinutos;
    }

    public TareaData getTarea() {
        return tarea;
    }

    public int getTiempoRealMinutos() {
        return tiempoRealMinutos;
    }

    public String getTiempoRealTexto() {
        if (tiempoRealMinutos == 0) {
            return "0 min";
        }
        int horas = tiempoRealMinutos / 60;
        int resto = tiempoRealMinutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        if (resto == 0) {
            return horas + " h";
        }
        return horas + " h " + resto + " min";
    }
}
