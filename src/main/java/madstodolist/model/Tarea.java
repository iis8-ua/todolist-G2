package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "tareas")
public class Tarea implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private String titulo;

    // Relación muchos-a-uno entre tareas y usuario.
    // Puede ser null cuando una tarea de equipo queda sin responsable.
    @ManyToOne(optional = true)
    // Nombre de la columna en la BD que guarda físicamente
    // el ID del usuario con el que está asociado una tarea
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(optional = true)
    @JoinColumn(name = "equipo_id")
    private Equipo equipo;

    @ManyToOne
    @JoinColumn(name = "asignada_por_id")
    private Usuario asignadaPor;

    // Relación muchos-a-uno entre tareas y proyecto
    @ManyToOne
    @JoinColumn(name = "proyecto_id")
    private Proyecto proyecto;

    private Prioridad prioridad = null;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado = Estado.TODO;

    private boolean destacada = false;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ColorTarea color = null;

    @ManyToOne
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(name = "fecha_limite")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaLimite;

    @Column(name = "fecha_planificada")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaPlanificada;

    @Column(name = "duracion_minutos")
    private Integer duracionMinutos;

    @Column(nullable = false)
    private boolean archivada = false;

    @OneToMany(mappedBy = "tarea", cascade = CascadeType.ALL, orphanRemoval = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Set<Comentario> comentarios = new HashSet<>();

    @NotNull
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion", nullable = false)
    private Date fechaCreacion;

    @NotNull
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_ultima_modificacion", nullable = false)
    private Date fechaUltimaModificacion;

    @OneToMany(mappedBy = "tarea", cascade = CascadeType.ALL, orphanRemoval = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Set<Historial> historial = new HashSet<>();

    // Constructor vacío necesario para JPA/Hibernate.
    // No debe usarse desde la aplicación.
    public Tarea() {
    }

    // Al crear una tarea la asociamos automáticamente a un usuario
    public Tarea(Usuario usuario, String titulo) {
        this.titulo = titulo;
        this.fechaCreacion = new Date();
        this.fechaUltimaModificacion = this.fechaCreacion;
        setUsuario(usuario); // Esto añadirá la tarea a la lista de tareas del usuario
    }

    // Constructor para tareas de equipo.
    // El creador se pasa como responsable inicial.
    public Tarea(Equipo equipo, Usuario usuario, String titulo) {
        this.titulo = titulo;
        this.fechaCreacion = new Date();
        this.fechaUltimaModificacion = this.fechaCreacion;
        this.equipo = equipo;
        if (usuario != null) {
            setUsuario(usuario);
        }
    }

    // Getters y setters básicos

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

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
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

    public boolean isArchivada() {
        return archivada;
    }

    public void setArchivada(boolean archivada) {
        this.archivada = archivada;
    }

    public Set<Comentario> getComentarios() {
        return comentarios;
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

    public Set<Historial> getHistorial() {
        return historial;
    }

    // Getters y setters de la relación muchos-a-uno con Usuario

    public Usuario getUsuario() {
        return usuario;
    }

    // Método para establecer la relación con el usuario

    public void setUsuario(Usuario usuario) {
        if (this.usuario == usuario) {
            return;
        }
        Usuario anterior = this.usuario;
        if (anterior != null) {
            anterior.getTareas().remove(this);
        }
        this.usuario = usuario;
        if (usuario != null) {
            usuario.addTarea(this);
        }
    }

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        this.equipo = equipo;
    }

    public void reasignarA(Usuario nuevoResponsable) {
        if (Objects.equals(this.usuario, nuevoResponsable)) {
            return;
        }
        Usuario anterior = this.usuario;
        if (anterior != null) {
            anterior.getTareas().remove(this);
        }
        this.usuario = nuevoResponsable;
        if (nuevoResponsable != null && !nuevoResponsable.getTareas().contains(this)) {
            nuevoResponsable.getTareas().add(this);
        }
    }

    public Usuario getAsignadaPor() {
        return asignadaPor;
    }

    public void setAsignadaPor(Usuario asignadaPor) {
        this.asignadaPor = asignadaPor;
    }

    // Getters y setters de la relación muchos-a-uno con Proyecto

    public Proyecto getProyecto() {
        return proyecto;
    }

    public void setProyecto(Proyecto proyecto) {
        if (this.proyecto != proyecto) {
            Proyecto proyectoAnterior = this.proyecto;
            if (proyectoAnterior != null) {
                proyectoAnterior.getTareas().remove(this);
            }
            this.proyecto = proyecto;
            if (proyecto != null) {
                proyecto.addTarea(this);
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Tarea tarea = (Tarea) o;
        if (id != null && tarea.id != null)
            // Si tenemos los ID, comparamos por ID
            return Objects.equals(id, tarea.id);
        // si no comparamos por campos obligatorios
        return Objects.equals(titulo, tarea.titulo) &&
                Objects.equals(usuario, tarea.usuario);
    }

    @Override
    public int hashCode() {
        return Objects.hash(titulo, usuario);
    }
}
