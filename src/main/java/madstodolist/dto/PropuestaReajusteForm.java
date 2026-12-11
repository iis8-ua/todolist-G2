package madstodolist.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.Date;

public class PropuestaReajusteForm {

    private Long idTarea;
    private boolean mover;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime nuevaFecha;
    private TareaData tarea;
    private Date fechaOriginal;
    private boolean noCabe;
    private boolean sinHueco;
    private String error;

    public Long getIdTarea() {
        return idTarea;
    }

    public void setIdTarea(Long idTarea) {
        this.idTarea = idTarea;
    }

    public boolean isMover() {
        return mover;
    }

    public void setMover(boolean mover) {
        this.mover = mover;
    }

    public LocalDateTime getNuevaFecha() {
        return nuevaFecha;
    }

    public void setNuevaFecha(LocalDateTime nuevaFecha) {
        this.nuevaFecha = nuevaFecha;
    }

    public TareaData getTarea() {
        return tarea;
    }

    public void setTarea(TareaData tarea) {
        this.tarea = tarea;
    }

    public Date getFechaOriginal() {
        return fechaOriginal;
    }

    public void setFechaOriginal(Date fechaOriginal) {
        this.fechaOriginal = fechaOriginal;
    }

    public boolean isNoCabe() {
        return noCabe;
    }

    public void setNoCabe(boolean noCabe) {
        this.noCabe = noCabe;
    }

    public boolean isSinHueco() {
        return sinHueco;
    }

    public void setSinHueco(boolean sinHueco) {
        this.sinHueco = sinHueco;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
