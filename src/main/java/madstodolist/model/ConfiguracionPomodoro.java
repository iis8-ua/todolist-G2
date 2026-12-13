package madstodolist.model;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "configuraciones_pomodoro")
public class ConfiguracionPomodoro implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(name = "minutos_trabajo", nullable = false)
    private Integer minutosTrabajo = 25;

    @Column(name = "minutos_descanso", nullable = false)
    private Integer minutosDescanso = 5;

    @Column(name = "minutos_descanso_largo", nullable = false)
    private Integer minutosDescansoLargo = 15;

    @Column(name = "pomodoros_hasta_descanso_largo", nullable = false)
    private Integer pomodorosHastaDescansoLargo = 4;

    public ConfiguracionPomodoro() {
    }

    public ConfiguracionPomodoro(Usuario usuario) {
        this.usuario = usuario;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Integer getMinutosTrabajo() {
        return minutosTrabajo;
    }

    public void setMinutosTrabajo(Integer minutosTrabajo) {
        this.minutosTrabajo = minutosTrabajo;
    }

    public Integer getMinutosDescanso() {
        return minutosDescanso;
    }

    public void setMinutosDescanso(Integer minutosDescanso) {
        this.minutosDescanso = minutosDescanso;
    }

    public Integer getMinutosDescansoLargo() {
        return minutosDescansoLargo;
    }

    public void setMinutosDescansoLargo(Integer minutosDescansoLargo) {
        this.minutosDescansoLargo = minutosDescansoLargo;
    }

    public Integer getPomodorosHastaDescansoLargo() {
        return pomodorosHastaDescansoLargo;
    }

    public void setPomodorosHastaDescansoLargo(Integer pomodorosHastaDescansoLargo) {
        this.pomodorosHastaDescansoLargo = pomodorosHastaDescansoLargo;
    }
}
