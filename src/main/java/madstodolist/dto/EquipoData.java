package madstodolist.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class EquipoData {
    private Long id;
    private String nombre;
    private String imagen;
    private Long creadorId;
    private String creadorNombre;
    private int numeroMiembros;
    private List<Long> administradorIds = new ArrayList<>();

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public void setCreadorId(Long creadorId){this.creadorId = creadorId; }

    public Long getCreadorId(){return creadorId; }

    public void setCreadorNombre(String creadorNombre){this.creadorNombre = creadorNombre; }

    public String getCreadorNombre(){return creadorNombre; }

    public int getNumeroMiembros() {
        return numeroMiembros;
    }

    public void setNumeroMiembros(int numeroMiembros) {
        this.numeroMiembros = numeroMiembros;
    }

    public void setAdministradorIds(List<Long> administradorIds) {
        this.administradorIds = administradorIds;
    }

    public List<Long> getAdministradorIds() {
        return administradorIds;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EquipoData equipo = (EquipoData) o;
        if (id != null && equipo.id != null)
            // Si tenemos los ID, comparamos por ID
            return Objects.equals(id, equipo.id);
        // si no comparamos por campos obligatorios
        return nombre.equals(equipo.nombre);
    }

    @Override
    public int hashCode() {
        // Generamos un hash basado en los campos obligatorios
        return Objects.hash(nombre);
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }
}