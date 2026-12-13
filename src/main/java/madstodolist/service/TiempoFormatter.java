package madstodolist.service;

public final class TiempoFormatter {

    private TiempoFormatter() {
    }

    public static String formatearMinutos(int minutos) {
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
