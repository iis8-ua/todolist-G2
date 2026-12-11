package madstodolist.dto;

import java.util.Date;

public class PropuestaReajuste {

    private final TareaData tarea;
    private final Date fechaOriginal;
    private final Date nuevaFecha;
    private final boolean noCabe;
    private final boolean sinHueco;

    public PropuestaReajuste(TareaData tarea, Date fechaOriginal, Date nuevaFecha, boolean noCabe) {
        this(tarea, fechaOriginal, nuevaFecha, noCabe, false);
    }

    public PropuestaReajuste(TareaData tarea, Date fechaOriginal, Date nuevaFecha,
            boolean noCabe, boolean sinHueco) {
        this.tarea = tarea;
        this.fechaOriginal = fechaOriginal;
        this.nuevaFecha = nuevaFecha;
        this.noCabe = noCabe;
        this.sinHueco = sinHueco;
    }

    public TareaData getTarea() {
        return tarea;
    }

    public Date getFechaOriginal() {
        return fechaOriginal;
    }

    public Date getNuevaFecha() {
        return nuevaFecha;
    }

    public boolean isNoCabe() {
        return noCabe;
    }

    public boolean isSinHueco() {
        return sinHueco;
    }
}
