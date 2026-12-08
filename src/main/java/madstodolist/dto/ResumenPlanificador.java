package madstodolist.dto;

public class ResumenPlanificador {

    private final int minutosPlanificados;
    private final int minutosCompletados;
    private final int minutosRestantes;
    private final int porcentaje;

    public ResumenPlanificador(int minutosPlanificados, int minutosCompletados) {
        this.minutosPlanificados = minutosPlanificados;
        this.minutosCompletados = minutosCompletados;
        this.minutosRestantes = Math.max(minutosPlanificados - minutosCompletados, 0);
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

    public String getPlanificadoTexto() {
        return formatearMinutos(minutosPlanificados);
    }

    public String getCompletadoTexto() {
        return formatearMinutos(minutosCompletados);
    }

    public String getRestanteTexto() {
        return formatearMinutos(minutosRestantes);
    }

    private static String formatearMinutos(int minutos) {
        int horas = minutos / 60;
        int resto = minutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        if (resto == 0) {
            return horas + " h";
        }
        return horas + " h " + resto + " min";
    }
}
