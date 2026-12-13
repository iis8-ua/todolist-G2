package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.LoginData;
import madstodolist.dto.RegistroData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;

@Controller
public class LoginController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    @GetMapping("/")
    public String home(Model model) {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm(Model model) {
        model.addAttribute("loginData", new LoginData());
        return "formLogin";
    }

    @PostMapping("/login")
    public String loginSubmit(@ModelAttribute LoginData loginData, Model model, HttpSession session) {

        // Llamada al servicio para comprobar si el login es correcto
        UsuarioService.LoginStatus loginStatus = usuarioService.login(loginData.geteMail(), loginData.getPassword());

        if (loginStatus == UsuarioService.LoginStatus.LOGIN_OK) {
            UsuarioData usuario = usuarioService.findByEmail(loginData.geteMail());

            managerUserSession.logearUsuario(usuario.getId());

            if (usuario.isAdministrador()) {
                return "redirect:/registrados";
            }
            return "redirect:/usuarios/" + usuario.getId() + "/tareas";
        } else if (loginStatus == UsuarioService.LoginStatus.USER_NOT_FOUND) {
            model.addAttribute("error", "No existe usuario");
            return "formLogin";
        } else if (loginStatus == UsuarioService.LoginStatus.USER_BLOCKED) {
            model.addAttribute("error", "El acceso de este usuario está bloqueado");
            return "formLogin";
        } else if (loginStatus == UsuarioService.LoginStatus.USER_NOT_CONFIRMED) {
            model.addAttribute("error", "Debes confirmar tu correo electrónico antes de iniciar sesión.");
            model.addAttribute("mostrarReenviarConfirmacion", true);
            model.addAttribute("emailConfirmacion", loginData.geteMail());
            return "formLogin";
        } else if (loginStatus == UsuarioService.LoginStatus.ERROR_PASSWORD) {
            model.addAttribute("error", "Contraseña incorrecta");
            return "formLogin";
        }
        return "formLogin";
    }

    @GetMapping("/registro")
    public String registroForm(Model model) {
        model.addAttribute("registroData", new RegistroData());
        model.addAttribute("puedeSerAdministrador", !usuarioService.existeAdministrador());
        return "formRegistro";
    }

    @PostMapping("/registro")
    public String registroSubmit(@Valid RegistroData registroData, BindingResult result, Model model,
                                 RedirectAttributes flash) {

        if (result.hasErrors()) {
            model.addAttribute("puedeSerAdministrador", !usuarioService.existeAdministrador());
            return "formRegistro";
        }

        if (usuarioService.findByEmail(registroData.getEmail()) != null) {
            model.addAttribute("registroData", registroData);
            model.addAttribute("puedeSerAdministrador", !usuarioService.existeAdministrador());
            model.addAttribute("error", "El usuario " + registroData.getEmail() + " ya existe");
            return "formRegistro";
        }

        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(registroData.getEmail());
        usuario.setPassword(registroData.getPassword());
        usuario.setFechaNacimiento(registroData.getFechaNacimiento());
        usuario.setNombre(registroData.getNombre());
        usuario.setAdministrador(registroData.isAdministrador());

        usuarioService.registrar(usuario);
        flash.addFlashAttribute("mensaje", "Te hemos enviado un correo de confirmación. Revisa tu bandeja de entrada para activar tu cuenta.");
        return "redirect:/login";
    }

    @GetMapping("/confirmar")
    public String confirmarCuenta(@RequestParam("token") String token, RedirectAttributes flash) {
        UsuarioService.ConfirmResult resultado = usuarioService.confirmarCuenta(token);

        switch (resultado.getStatus()) {
            case OK:
                flash.addFlashAttribute("mensaje", "Tu cuenta ha sido confirmada correctamente. Ya puedes iniciar sesión.");
                break;
            case ALREADY_CONFIRMED:
                flash.addFlashAttribute("mensaje", "Esta cuenta ya estaba confirmada. Ya puedes iniciar sesión.");
                break;
            case ALREADY_USED:
                flash.addFlashAttribute("error", "Este enlace de confirmación ya ha sido utilizado.");
                break;
            case EXPIRED:
                flash.addFlashAttribute("error", "El enlace de confirmación ha caducado. Solicita un nuevo correo de confirmación.");
                flash.addFlashAttribute("mostrarReenviarConfirmacion", true);
                flash.addFlashAttribute("emailConfirmacion", resultado.getEmail());
                break;
            case INVALID:
            default:
                flash.addFlashAttribute("error", "El enlace de confirmación no es válido.");
                break;
        }

        return "redirect:/login";
    }

    @GetMapping("/confirmar/reenviar")
    public String reenviarConfirmacionForm(Model model) {
        if (!model.containsAttribute("emailConfirmacion")) {
            model.addAttribute("emailConfirmacion", "");
        }
        return "formReenviarConfirmacion";
    }

    @PostMapping("/confirmar/reenviar")
    public String reenviarConfirmacion(@RequestParam(value = "email", required = false) String email,
                                       RedirectAttributes flash) {
        try {
            usuarioService.reenviarConfirmacion(email);
            flash.addFlashAttribute("mensaje", "Te hemos enviado un nuevo correo de confirmación.");
            return "redirect:/login";
        } catch (Exception e) {
            flash.addFlashAttribute("error", e.getMessage());
            flash.addFlashAttribute("emailConfirmacion", email);
            return "redirect:/confirmar/reenviar";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        managerUserSession.logout();
        return "redirect:/login";
    }
}
