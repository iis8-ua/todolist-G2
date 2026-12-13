package madstodolist.model;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "equipo_usuario", uniqueConstraints = @UniqueConstraint(name = "equipo_usuario_equipo_usuario_uk", columnNames = {"fk_equipo", "fk_usuario"}))
public class EquipoUsuario implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_equipo")
    private Equipo equipo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_usuario")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RolEquipo rol;

    public EquipoUsuario() {
    }

    public EquipoUsuario(Equipo equipo, Usuario usuario, RolEquipo rol) {
        this.equipo = equipo;
        this.usuario = usuario;
        this.rol = rol;
    }

    public Long getId() { return id; }
    public Equipo getEquipo() { return equipo; }
    public Usuario getUsuario() { return usuario; }
    public RolEquipo getRol() { return rol; }
    public void setRol(RolEquipo rol) { this.rol = rol; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EquipoUsuario)) return false;
        EquipoUsuario that = (EquipoUsuario) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}