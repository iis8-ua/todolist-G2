package madstodolist.dto;

import madstodolist.model.TipoSesion;

import java.io.Serializable;
import java.util.Date;

public class SesionTrabajoData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long tareaId;
    private Long usuarioId;
    private Date inicio;
    private Date fin;
    private Integer duracionMinutos;
    private TipoSesion tipo;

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

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Date getInicio() {
        return inicio;
    }

    public void setInicio(Date inicio) {
        this.inicio = inicio;
    }

    public Date getFin() {
        return fin;
    }

    public void setFin(Date fin) {
        this.fin = fin;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(Integer duracionMinutos) {
        this.duracionMinutos = duracionMinutos;
    }

    public TipoSesion getTipo() {
        return tipo;
    }

    public void setTipo(TipoSesion tipo) {
        this.tipo = tipo;
    }

    public String getDuracionTexto() {
        if (duracionMinutos == null) {
            return "0 min";
        }
        int horas = duracionMinutos / 60;
        int resto = duracionMinutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        if (resto == 0) {
            return horas + " h";
        }
        return horas + " h " + resto + " min";
    }

    public String getTipoTexto() {
        if (tipo == null) {
            return "";
        }
        return tipo == TipoSesion.POMODORO ? "Pomodoro" : "Tiempo estimado";
    }
}
