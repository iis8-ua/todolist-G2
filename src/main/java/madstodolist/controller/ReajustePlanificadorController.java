package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.PropuestaReajuste;
import madstodolist.dto.PropuestaReajusteForm;
import madstodolist.dto.ReajusteForm;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.ReajustePlanificadorService;
import madstodolist.service.ReajustePlanificadorServiceException;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Controller
public class ReajustePlanificadorController {

    @Autowired
    private ReajustePlanificadorService reajustePlanificadorService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private ManagerUserSession managerUserSession;

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado)) {
            throw new UsuarioNoLogeadoException();
        }
    }

    private LocalDate parseFecha(String fechaParam) {
        try {
            return (fechaParam == null || fechaParam.isEmpty())
                    ? LocalDate.now()
                    : LocalDate.parse(fechaParam);
        } catch (DateTimeParseException e) {
            return LocalDate.now();
        }
    }

    private String fechaTexto(LocalDate fecha) {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern(
                "EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "ES"));
        String texto = formato.format(fecha);
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    @GetMapping("/usuarios/{id}/planificador/reajustar")
    public String verReajuste(@PathVariable(value = "id") Long idUsuario,
            @RequestParam(value = "fecha", required = false) String fechaParam,
            Model model, HttpSession session) {
        comprobarUsuarioLogeado(idUsuario);

        LocalDate fecha = parseFecha(fechaParam);
        boolean reprogramacion = fecha.isBefore(LocalDate.now());
        List<PropuestaReajuste> propuestas = reprogramacion
                ? reajustePlanificadorService.reprogramarPendientes(
                        idUsuario, fecha, LocalDateTime.now())
                : reajustePlanificadorService.calcularReajuste(
                        idUsuario, fecha, LocalDateTime.now());
        UsuarioData usuario = usuarioService.findById(idUsuario);

        ReajusteForm reajusteForm = new ReajusteForm();
        for (PropuestaReajuste propuesta : propuestas) {
            PropuestaReajusteForm item = new PropuestaReajusteForm();
            item.setIdTarea(propuesta.getTarea().getId());
            item.setTarea(propuesta.getTarea());
            item.setFechaOriginal(propuesta.getFechaOriginal());
            item.setNoCabe(propuesta.isNoCabe());
            item.setSinHueco(propuesta.isSinHueco());
            item.setMover(!propuesta.isNoCabe() && !propuesta.isSinHueco());
            if (propuesta.getNuevaFecha() != null) {
                item.setNuevaFecha(propuesta.getNuevaFecha().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDateTime());
            }
            reajusteForm.getPropuestas().add(item);
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaTexto", fechaTexto(fecha));
        model.addAttribute("reprogramacion", reprogramacion);
        model.addAttribute("reajusteForm", reajusteForm);
        model.addAttribute("propuestas", propuestas);
        return "reajustePlanificador";
    }

    @PostMapping("/usuarios/{id}/planificador/reajustar")
    public String aplicarReajuste(@PathVariable(value = "id") Long idUsuario,
            @RequestParam(value = "fecha", required = false) String fechaParam,
            @ModelAttribute("reajusteForm") ReajusteForm reajusteForm,
            BindingResult result, Model model,
            RedirectAttributes flash, HttpSession session) {
        comprobarUsuarioLogeado(idUsuario);

        LocalDate fecha = parseFecha(fechaParam);
        if (!reajusteForm.getPropuestas().isEmpty()) {
            if (result.hasErrors()) {
                model.addAttribute("error", "Revisa las fechas indicadas.");
                return mostrarReajuste(idUsuario, fecha, reajusteForm, model);
            }
            try {
                reajustePlanificadorService.aplicarReajusteManual(
                        idUsuario, fecha, reajusteForm.getPropuestas(), LocalDateTime.now());
                flash.addFlashAttribute("mensaje", "Reajuste aplicado correctamente");
            } catch (ReajustePlanificadorServiceException e) {
                for (PropuestaReajusteForm item : reajusteForm.getPropuestas()) {
                    if (Objects.equals(item.getIdTarea(), e.getIdTarea())) {
                        item.setError(e.getMessage());
                    }
                }
                model.addAttribute("error", e.getMessage());
                return mostrarReajuste(idUsuario, fecha, reajusteForm, model);
            }
        } else if (fecha.isBefore(LocalDate.now())) {
            reajustePlanificadorService.aplicarReprogramacion(
                    idUsuario, fecha, LocalDateTime.now());
            flash.addFlashAttribute("mensaje", "Pendientes reprogramados correctamente");
        } else {
            reajustePlanificadorService.aplicarReajuste(
                    idUsuario, fecha, LocalDateTime.now());
            flash.addFlashAttribute("mensaje", "Día reajustado correctamente");
        }
        return "redirect:/usuarios/" + idUsuario + "/planificador?fecha=" + fecha;
    }

    private String mostrarReajuste(Long idUsuario, LocalDate fecha,
            ReajusteForm reajusteForm, Model model) {
        UsuarioData usuario = usuarioService.findById(idUsuario);
        for (PropuestaReajusteForm item : reajusteForm.getPropuestas()) {
            TareaData tarea = tareaService.findById(item.getIdTarea());
            item.setTarea(tarea);
            item.setFechaOriginal(tarea != null ? tarea.getFechaPlanificada() : null);
            item.setNoCabe(false);
            item.setSinHueco(false);
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaTexto", fechaTexto(fecha));
        model.addAttribute("reprogramacion", fecha.isBefore(LocalDate.now()));
        model.addAttribute("reajusteForm", reajusteForm);
        return "reajustePlanificador";
    }
}
