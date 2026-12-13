package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.TareaData;
import madstodolist.model.Estado;
import madstodolist.model.TipoSesion;
import madstodolist.service.SesionTrabajoService;
import madstodolist.service.SesionTrabajoServiceException;
import madstodolist.service.TareaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@Controller
public class SesionTrabajoController {

    @Autowired
    private SesionTrabajoService sesionTrabajoService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private ManagerUserSession managerUserSession;

    @PostMapping("/tareas/{id}/sesiones")
    public String registrarSesion(@PathVariable(value = "id") Long idTarea,
            @RequestParam("inicio") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") Date inicio,
            @RequestParam("fin") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") Date fin,
            @RequestParam("tipo") TipoSesion tipo,
            @RequestParam(value = "duracionMinutos", required = false) Integer duracionMinutos,
            @RequestParam(value = "finalizar", required = false, defaultValue = "false") boolean finalizar,
            RedirectAttributes flash, HttpSession session) {

        Long idUsuario = managerUserSession.usuarioLogeado();
        if (idUsuario == null) {
            throw new UsuarioNoLogeadoException();
        }

        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        if (!idUsuario.equals(tarea.getUsuarioId())) {
            throw new UsuarioNoLogeadoException();
        }

        try {
            sesionTrabajoService.registrarSesion(idTarea, idUsuario, inicio, fin, tipo, duracionMinutos);
            if (finalizar) {
                tareaService.cambiaEstadoTarea(idTarea, Estado.DONE);
            }

            int tiempoReal = sesionTrabajoService.tiempoRealTarea(idTarea);
            if (tarea.getDuracionMinutos() != null
                    && tiempoReal > tarea.getDuracionMinutos()) {
                int exceso = tiempoReal - tarea.getDuracionMinutos();
                flash.addFlashAttribute("avisoReajuste",
                        "Has dedicado " + exceso
                                + " minutos más de lo estimado. ¿Reajustar las tareas siguientes?");
                LocalDate fechaReajuste = tarea.getFechaPlanificada() != null
                        ? tarea.getFechaPlanificada().toInstant()
                                .atZone(ZoneId.systemDefault()).toLocalDate()
                        : LocalDate.now();
                flash.addFlashAttribute("fechaReajuste", fechaReajuste.toString());
            }

            flash.addFlashAttribute("mensaje", "Sesión registrada correctamente");
        } catch (SesionTrabajoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tareas/" + idTarea;
    }
}
