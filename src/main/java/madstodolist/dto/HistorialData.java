package madstodolist.dto;

import madstodolist.model.TipoHistorial;

import java.io.Serializable;
import java.util.Date;

public class HistorialData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long tareaId;
    private TipoHistorial tipo;
    private String descripcion;
    private Date fecha;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTareaId() {
        return tareaId;
    }

    public void setTareaId(Long tareaId) {
        this.tareaId = tareaId;
    }

    public TipoHistorial getTipo() {
        return tipo;
    }

    public void setTipo(TipoHistorial tipo) {
        this.tipo = tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }
}
