package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "equipos")
public class Equipo implements Serializable{

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private String nombre;
    @Column(name = "imagen")
    private String imagen;

    @ManyToOne
    @JoinColumn(name = "creador_id")
    private Usuario creador;

    @OneToMany(mappedBy = "equipo", cascade = CascadeType.ALL, orphanRemoval = true)
    Set<EquipoUsuario> membresias = new HashSet<>();

    public Equipo(){
    }

    public Equipo(String nombre){
        this.nombre=nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id){
        this.id=id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Set<EquipoUsuario> getMembresias() {
        return membresias;
    }

    public Set<Usuario> getUsuarios() {
        Set<Usuario> usuarios = new HashSet<>();
        for (EquipoUsuario membresia : membresias) {
            usuarios.add(membresia.getUsuario());
        }
        return usuarios;
    }

    public Usuario getCreador() {
        return creador;
    }

    public void setCreador(Usuario creador) {
        this.creador = creador;
    }

    public void addMembresia(EquipoUsuario membresia) {
        membresias.add(membresia);
        membresia.getUsuario().getMembresias().add(membresia);
    }

    public void addUsuario(Usuario usuario) {
        addUsuario(usuario, RolEquipo.MIEMBRO);
    }

    public void addUsuario(Usuario usuario, RolEquipo rol) {
        for (EquipoUsuario membresia : membresias) {
            if (membresia.getUsuario().equals(usuario)) {
                membresia.setRol(rol);
                return;
            }
        }
        addMembresia(new EquipoUsuario(this, usuario, rol));
    }

    public void removeUsuario(Usuario usuario) {
        EquipoUsuario membresia = getMembresia(usuario);
        if (membresia != null) {
            membresias.remove(membresia);
            usuario.getMembresias().remove(membresia);
        }
    }

    public EquipoUsuario getMembresia(Usuario usuario) {
        for (EquipoUsuario membresia : membresias) {
            if (membresia.getUsuario().equals(usuario)) {
                return membresia;
            }
        }
        return null;
    }

    public RolEquipo getRol(Usuario usuario) {
        EquipoUsuario membresia = getMembresia(usuario);
        return membresia != null ? membresia.getRol() : null;
    }

    public Set<Usuario> getAdministradores() {
        Set<Usuario> administradores = new HashSet<>();
        for (EquipoUsuario membresia : membresias) {
            if (membresia.getRol() == RolEquipo.ADMIN) {
                administradores.add(membresia.getUsuario());
            }
        }
        return administradores;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Equipo equipo = (Equipo) o;
        if (id != null && equipo.id != null)
            // Si tenemos los ID, comparamos por ID
            return Objects.equals(id, equipo.id);
        // si no comparamos por campos obligatorios
        return nombre.equals(equipo.nombre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre);
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }
}
