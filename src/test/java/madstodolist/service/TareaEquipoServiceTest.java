package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.HistorialData;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.model.TipoHistorial;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoServiceTest {

    @Autowired
    TareaService tareaService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    HistorialService historialService;

    @Autowired
    SubtareaService subtareaService;

    private UsuarioData usuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        usuario.setNombre(nombre);
        return usuarioService.registrar(usuario);
    }

    private Map<String, Long> equipoConMiembros() {
        UsuarioData admin = usuario("admin@ua", "Admin");
        UsuarioData miembro = usuario("miembro@ua", "Miembro");
        UsuarioData otro = usuario("otro@ua", "Otro");

        EquipoData equipo = equipoService.crearEquipo("Equipo Test", admin.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        Map<String, Long> ids = new HashMap<>();
        ids.put("equipoId", equipo.getId());
        ids.put("adminId", admin.getId());
        ids.put("miembroId", miembro.getId());
        ids.put("otroId", otro.getId());
        return ids;
    }

    @Test
    public void crearTareaEquipoAsignaEquipoYCreadorComoResponsable() {
        Map<String, Long> ids = equipoConMiembros();

        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThat(tarea.getEquipoId()).isEqualTo(ids.get("equipoId"));
        assertThat(tarea.getUsuarioId()).isEqualTo(ids.get("adminId"));
        assertThat(tarea.getTitulo()).isEqualTo("Tarea del equipo");
    }

    @Test
    public void crearTareaEquipoRegistraHistorialCreacion() {
        Map<String, Long> ids = equipoConMiembros();

        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThat(historialService.historialTarea(tarea.getId()))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.CREACION);
    }

    @Test
    public void noMiembroNoPuedeCrearTareaEquipo() {
        Map<String, Long> ids = equipoConMiembros();

        assertThatThrownBy(() -> tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("otroId"), "Tarea no permitida"))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("miembros");
    }

    @Test
    public void tareaPersonalNoApareceEnTareasDelEquipo() {
        Map<String, Long> ids = equipoConMiembros();

        tareaService.nuevaTareaUsuario(ids.get("miembroId"), "Tarea personal");
        tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        List<TareaData> tareas = tareaService.tareasEquipo(
                ids.get("equipoId"), ids.get("miembroId"));

        assertThat(tareas).extracting(TareaData::getTitulo)
                .containsExactly("Tarea del equipo");
    }

    @Test
    public void tareaDeEquipoNoApareceEnListadoPersonal() {
        Map<String, Long> ids = equipoConMiembros();

        tareaService.nuevaTareaUsuario(ids.get("adminId"), "Tarea personal");
        tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea de equipo");

        List<TareaData> tareas = tareaService.allTareasUsuario(ids.get("adminId"));

        assertThat(tareas).extracting(TareaData::getTitulo)
                .contains("Tarea personal")
                .doesNotContain("Tarea de equipo");
    }

    @Test
    public void soloMiembrosVenTareasDelEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThatThrownBy(() -> tareaService.tareasEquipo(
                ids.get("equipoId"), ids.get("otroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("miembros");
    }

    @Test
    public void asignarTareaEquipoCambiaResponsableYConservaEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        TareaData asignada = tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));

        assertThat(asignada.getUsuarioId()).isEqualTo(ids.get("miembroId"));
        assertThat(asignada.getEquipoId()).isEqualTo(ids.get("equipoId"));
    }

    @Test
    public void miembroPuedeAsignarTareaEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        TareaData asignada = tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("miembroId"), ids.get("adminId"));

        assertThat(asignada.getUsuarioId()).isEqualTo(ids.get("adminId"));
        assertThat(asignada.getEquipoId()).isEqualTo(ids.get("equipoId"));
    }

    @Test
    public void asignarTareaEquipoRegistraHistorialAsignacion() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));

        assertThat(historialService.historialTarea(tarea.getId()))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.ASIGNACION);
    }

    @Test
    public void noAsignarAUsuarioDeOtroEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThatThrownBy(() -> tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("otroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("mismo equipo");
    }

    @Test
    public void noAsignarASiMismo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThatThrownBy(() -> tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("adminId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("a ti mismo");
    }

    @Test
    public void noAsignarTareaPersonal() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData personal = tareaService.nuevaTareaUsuario(
                ids.get("adminId"), "Tarea personal");

        assertThatThrownBy(() -> tareaService.asignarTareaEquipo(
                ids.get("equipoId"), personal.getId(),
                ids.get("adminId"), ids.get("miembroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("tareas de equipo");
    }

    @Test
    public void noMiembroNoPuedeAsignarTareaEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");

        assertThatThrownBy(() -> tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("otroId"), ids.get("miembroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("miembros");
    }

    @Test
    public void alSalirMiembroTareasQuedanSinResponsable() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");
        tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));

        equipoService.eliminarUsuarioDeEquipo(
                ids.get("equipoId"), ids.get("miembroId"));

        TareaData tareaBD = tareaService.findById(tarea.getId());
        assertThat(tareaBD.getUsuarioId()).isNull();
        assertThat(tareaBD.getEquipoId()).isEqualTo(ids.get("equipoId"));
    }

    @Test
    public void otroMiembroPuedeAsignarTareaLiberada() {
        Map<String, Long> ids = equipoConMiembros();
        UsuarioData otroMiembro = usuario("miembro2@ua", "Miembro Dos");
        equipoService.añadirUsuarioAEquipo(ids.get("equipoId"), otroMiembro.getId());

        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");
        tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));

        equipoService.eliminarUsuarioDeEquipo(ids.get("equipoId"), ids.get("miembroId"));

        TareaData reasignada = tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), otroMiembro.getId());

        assertThat(reasignada.getUsuarioId()).isEqualTo(otroMiembro.getId());
    }

    @Test
    public void expulsarMiembroLiberaSusTareasDeEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");
        tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));

        equipoService.expulsarUsuarioDeEquipo(
                ids.get("equipoId"), ids.get("miembroId"), ids.get("adminId"));

        assertThat(tareaService.findById(tarea.getId()).getUsuarioId()).isNull();
    }

    @Test
    public void crearTareaEquipoConPrioridadYFechaLimite() {
        Map<String, Long> ids = equipoConMiembros();
        Date fecha = new Date();

        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea planificada",
                Prioridad.ALTO, fecha);

        assertThat(tarea.getPrioridad()).isEqualTo(Prioridad.ALTO);
        assertThat(tarea.getFechaLimite()).isNotNull();
        assertThat(tarea.getEstado()).isEqualTo(Estado.TODO);
    }

    @Test
    public void actualizarTareaEquipoCambiaEstadoPrioridadYFecha() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea gestionable");

        TareaData actualizada = tareaService.actualizaTareaEquipo(
                ids.get("equipoId"), tarea.getId(), ids.get("miembroId"),
                Estado.IN_PROGRESS, Prioridad.CRITICO, new Date());

        assertThat(actualizada.getEstado()).isEqualTo(Estado.IN_PROGRESS);
        assertThat(actualizada.getPrioridad()).isEqualTo(Prioridad.CRITICO);
        assertThat(actualizada.getFechaLimite()).isNotNull();
        assertThat(historialService.historialTarea(tarea.getId()))
                .extracting(HistorialData::getTipo)
                .contains(TipoHistorial.ESTADO, TipoHistorial.PRIORIDAD,
                        TipoHistorial.FECHA_LIMITE);
    }

    @Test
    public void asumirTareaEquipoSinResponsable() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea libre");
        tareaService.asignarTareaEquipo(
                ids.get("equipoId"), tarea.getId(),
                ids.get("adminId"), ids.get("miembroId"));
        equipoService.eliminarUsuarioDeEquipo(ids.get("equipoId"), ids.get("miembroId"));

        TareaData asumida = tareaService.asumirTareaEquipo(
                ids.get("equipoId"), tarea.getId(), ids.get("adminId"));

        assertThat(asumida.getUsuarioId()).isEqualTo(ids.get("adminId"));
    }

    @Test
    public void noAsumirTareaConResponsable() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea con responsable");

        assertThatThrownBy(() -> tareaService.asumirTareaEquipo(
                ids.get("equipoId"), tarea.getId(), ids.get("miembroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("ya tiene responsable");
    }

    @Test
    public void soloAdminPuedeEliminarTareaEquipo() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea eliminable");

        assertThatThrownBy(() -> tareaService.eliminarTareaEquipo(
                ids.get("equipoId"), tarea.getId(), ids.get("miembroId")))
                .isInstanceOf(TareaServiceException.class)
                .hasMessageContaining("administradores");

        tareaService.eliminarTareaEquipo(
                ids.get("equipoId"), tarea.getId(), ids.get("adminId"));

        assertThat(tareaService.findById(tarea.getId())).isNull();
    }

    @Test
    public void eliminarEquipoEliminaSusTareasYSubtareas() {
        Map<String, Long> ids = equipoConMiembros();
        TareaData tarea = tareaService.nuevaTareaEquipo(
                ids.get("equipoId"), ids.get("adminId"), "Tarea del equipo");
        SubtareaData subtarea = subtareaService.crear(
                tarea.getId(), ids.get("adminId"), "Subtarea de equipo");
        TareaData personal = tareaService.nuevaTareaUsuario(
                ids.get("adminId"), "Tarea personal");

        equipoService.eliminarEquipo(ids.get("equipoId"));

        assertThat(tareaService.findById(tarea.getId())).isNull();
        assertThat(subtareaService.findById(subtarea.getId())).isNull();
        assertThat(tareaService.findById(personal.getId())).isNotNull();
    }
}
