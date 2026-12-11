package madstodolist.dto;

public class ResumenPlanificador {

    private final int minutosPlanificados;
    private final int minutosCompletados;
    private final int minutosRestantes;
    private final int minutosJornada;
    private final int minutosLibres;
    private final int minutosExcedidos;
    private final int porcentaje;

    public ResumenPlanificador(int minutosPlanificados, int minutosCompletados, int minutosJornada) {
        this.minutosPlanificados = minutosPlanificados;
        this.minutosCompletados = minutosCompletados;
        this.minutosRestantes = Math.max(0, minutosPlanificados - minutosCompletados);
        this.minutosJornada = Math.max(0, minutosJornada);
        this.minutosLibres = Math.max(0, this.minutosJornada - minutosPlanificados);
        this.minutosExcedidos = Math.max(0, minutosPlanificados - this.minutosJornada);
        int calculado = minutosPlanificados == 0
                ? 0
                : (int) ((long) minutosCompletados * 100 / minutosPlanificados);
        this.porcentaje = Math.min(calculado, 100);
    }

    public int getMinutosPlanificados() {
        return minutosPlanificados;
    }

    public int getMinutosCompletados() {
        return minutosCompletados;
    }

    public int getMinutosRestantes() {
        return minutosRestantes;
    }

    public int getMinutosJornada() {
        return minutosJornada;
    }

    public int getMinutosLibres() {
        return minutosLibres;
    }

    public int getMinutosExcedidos() {
        return minutosExcedidos;
    }

    public int getPorcentaje() {
        return porcentaje;
    }
}
