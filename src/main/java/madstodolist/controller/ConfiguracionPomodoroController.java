package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.ConfiguracionPomodoroData;
import madstodolist.service.ConfiguracionPomodoroService;
import madstodolist.service.ConfiguracionPomodoroServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.validation.Valid;

@Controller
public class ConfiguracionPomodoroController {

    @Autowired
    private ConfiguracionPomodoroService configuracionPomodoroService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ManagerUserSession managerUserSession;

    private Long idUsuarioLogueado() {
        Long idUsuario = managerUserSession.usuarioLogeado();
        if (idUsuario == null) {
            throw new UsuarioNoLogeadoException();
        }
        return idUsuario;
    }

    @GetMapping("/cuenta/pomodoro")
    public String verConfiguracion(Model model) {
        Long idUsuario = idUsuarioLogueado();
        model.addAttribute("usuarioLogueado", usuarioService.findById(idUsuario));
        model.addAttribute("configuracion", configuracionPomodoroService.obtenerConfiguracion(idUsuario));
        return "formConfiguracionPomodoro";
    }

    @PostMapping("/cuenta/pomodoro")
    public String guardarConfiguracion(
            @Valid @ModelAttribute("configuracion") ConfiguracionPomodoroData configuracion,
            BindingResult result, Model model, RedirectAttributes flash) {
        Long idUsuario = idUsuarioLogueado();
        model.addAttribute("usuarioLogueado", usuarioService.findById(idUsuario));

        if (result.hasErrors()) {
            return "formConfiguracionPomodoro";
        }

        try {
            configuracionPomodoroService.guardarConfiguracion(idUsuario,
                    configuracion.getMinutosTrabajo(),
                    configuracion.getMinutosDescanso(),
                    configuracion.getMinutosDescansoLargo(),
                    configuracion.getPomodorosHastaDescansoLargo());
            flash.addFlashAttribute("mensaje", "Configuración Pomodoro guardada correctamente");
            return "redirect:/cuenta/pomodoro";
        } catch (ConfiguracionPomodoroServiceException e) {
            result.reject("errorConfiguracion", e.getMessage());
            return "formConfiguracionPomodoro";
        }
    }
}
