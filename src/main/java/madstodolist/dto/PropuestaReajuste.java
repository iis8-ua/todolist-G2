package madstodolist.dto;

import java.util.Date;

public class PropuestaReajuste {

    private final TareaData tarea;
    private final Date fechaOriginal;
    private final Date nuevaFecha;
    private final boolean noCabe;

    public PropuestaReajuste(TareaData tarea, Date fechaOriginal, Date nuevaFecha, boolean noCabe) {
        this.tarea = tarea;
        this.fechaOriginal = fechaOriginal;
        this.nuevaFecha = nuevaFecha;
        this.noCabe = noCabe;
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
}
