package madstodolist.dto;

public class ResumenPlanificador {

    private final int minutosPlanificados;
    private final int minutosCompletados;
    private final int minutosRestantes;
    private final int porcentaje;

    public ResumenPlanificador(int minutosPlanificados, int minutosCompletados) {
        this.minutosPlanificados = minutosPlanificados;
        this.minutosCompletados = minutosCompletados;
        this.minutosRestantes = Math.max(0, minutosPlanificados - minutosCompletados);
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

    public int getPorcentaje() {
        return porcentaje;
    }
}
