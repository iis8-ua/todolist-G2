package madstodolist.dto;

public class ResumenRetraso {

    private final int minutosRetraso;
    private final int tareasVencidas;

    public ResumenRetraso(int minutosRetraso, int tareasVencidas) {
        this.minutosRetraso = minutosRetraso;
        this.tareasVencidas = tareasVencidas;
    }

    public int getMinutosRetraso() {
        return minutosRetraso;
    }

    public int getTareasVencidas() {
        return tareasVencidas;
    }

    public boolean isHayRetraso() {
        return minutosRetraso > 0 && tareasVencidas > 0;
    }
}
