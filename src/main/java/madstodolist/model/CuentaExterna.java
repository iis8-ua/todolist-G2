package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "cuentas_externas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_cuenta_externa_provider_user", columnNames = {"provider", "provider_user_id"}),
                @UniqueConstraint(name = "uk_cuenta_externa_usuario_provider", columnNames = {"usuario_id", "provider"})
        })
public class CuentaExterna implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @NotNull
    @Column(nullable = false)
    private String provider;

    @NotNull
    @Column(name = "provider_user_id", nullable = false)
    private String providerUserId;

    private String email;

    public CuentaExterna() {}

    public CuentaExterna(Usuario usuario, String provider, String providerUserId, String email) {
        this.usuario = usuario;
        this.provider = provider;
        this.providerUserId = providerUserId;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getProviderUserId() { return providerUserId; }
    public void setProviderUserId(String providerUserId) { this.providerUserId = providerUserId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CuentaExterna)) return false;
        CuentaExterna that = (CuentaExterna) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
