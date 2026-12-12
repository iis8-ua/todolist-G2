package madstodolist.dto;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.dto.ProgresoSubtareas;
import madstodolist.dto.SubtareaData;
import org.springframework.format.annotation.DateTimeFormat;

// Data Transfer Object para la clase Tarea
public class TareaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String titulo;
    private Long usuarioId;
    private Long asignadaPorId;
    private String asignadaPorNombre;
    private ProyectoData proyecto;
    private Long proyectoId;
    private Long equipoId;
    private String equipoNombre;
    private String responsableNombre;
    private Prioridad prioridad = null;
    private Estado estado = Estado.TODO;
    private boolean destacada;
    private ColorTarea color = null;
    private Long categoriaId;
    private String categoriaNombre;
    private String categoriaColor;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private Date fechaLimite;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private Date fechaPlanificada;
    private Integer duracionMinutos;
    private boolean archivada = false;
    private Date fechaCreacion;
    private Date fechaUltimaModificacion;
    private List<SubtareaData> subtareas;
    private ProgresoSubtareas progresoSubtareas;

    // Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }

    public boolean isDestacada() {
        return destacada;
    }

    public void setDestacada(boolean destacada) {
        this.destacada = destacada;
    }

    public ColorTarea getColor() {
        return color;
    }

    public void setColor(ColorTarea color) {
        this.color = color;
    }

    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
    public String getCategoriaNombre() { return categoriaNombre; }
    public void setCategoriaNombre(String categoriaNombre) { this.categoriaNombre = categoriaNombre; }
    public String getCategoriaColor() { return categoriaColor; }
    public void setCategoriaColor(String categoriaColor) { this.categoriaColor = categoriaColor; }

    public boolean isArchivada() {
        return archivada;
    }

    public void setArchivada(boolean archivada) {
        this.archivada = archivada;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Long getAsignadaPorId() {
        return asignadaPorId;
    }

    public void setAsignadaPorId(Long asignadaPorId) {
        this.asignadaPorId = asignadaPorId;
    }

    public String getAsignadaPorNombre() {
        return asignadaPorNombre;
    }

    public void setAsignadaPorNombre(String asignadaPorNombre) {
        this.asignadaPorNombre = asignadaPorNombre;
    }

    public ProyectoData getProyecto() {
        return proyecto;
    }

    public Long getProyectoId() {
        return proyectoId;
    }

    public void setProyectoId(Long proyectoId) {
        this.proyectoId = proyectoId;
    }

    public void setProyecto(ProyectoData proyecto) {
        this.proyecto = proyecto;
    }

    public Long getEquipoId() {
        return equipoId;
    }

    public void setEquipoId(Long equipoId) {
        this.equipoId = equipoId;
    }

    public String getEquipoNombre() {
        return equipoNombre;
    }

    public void setEquipoNombre(String equipoNombre) {
        this.equipoNombre = equipoNombre;
    }

    public String getResponsableNombre() {
        return responsableNombre;
    }

    public void setResponsableNombre(String responsableNombre) {
        this.responsableNombre = responsableNombre;
    }

    public Date getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(Date fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public Date getFechaPlanificada() {
        return fechaPlanificada;
    }

    public void setFechaPlanificada(Date fechaPlanificada) {
        this.fechaPlanificada = fechaPlanificada;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(Integer duracionMinutos) {
        this.duracionMinutos = duracionMinutos;
    }

    public String getDuracionTexto() {
        if (duracionMinutos == null) {
            return "Sin duración";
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

    public String getRangoPlanificado() {
        if (fechaPlanificada == null) {
            return "";
        }
        SimpleDateFormat formato = new SimpleDateFormat("HH:mm");
        String inicio = formato.format(fechaPlanificada);
        if (duracionMinutos == null || duracionMinutos <= 0) {
            return inicio;
        }
        Calendar fin = Calendar.getInstance();
        fin.setTime(fechaPlanificada);
        fin.add(Calendar.MINUTE, duracionMinutos);
        return inicio + "–" + formato.format(fin.getTime());
    }

    public boolean isVencida() {
        return fechaLimite != null
                && fechaLimite.before(new Date())
                && estado != Estado.DONE;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Date getFechaUltimaModificacion() {
        return fechaUltimaModificacion;
    }

    public void setFechaUltimaModificacion(Date fechaUltimaModificacion) {
        this.fechaUltimaModificacion = fechaUltimaModificacion;
    }

    public List<SubtareaData> getSubtareas() {
        return subtareas;
    }

    public void setSubtareas(List<SubtareaData> subtareas) {
        this.subtareas = subtareas;
    }

    public ProgresoSubtareas getProgresoSubtareas() {
        return progresoSubtareas;
    }

    public void setProgresoSubtareas(ProgresoSubtareas progresoSubtareas) {
        this.progresoSubtareas = progresoSubtareas;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof TareaData))
            return false;
        TareaData tareaData = (TareaData) o;
        return Objects.equals(id, tareaData.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
