package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Controller
public class EquipoController {

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ManagerUserSession managerUserSession;

    private UsuarioData comprobarUsuarioLogeado() {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (idUsuarioLogeado == null) {
            throw new UsuarioNoLogeadoException();
        }
        return usuarioService.findById(idUsuarioLogeado);
    }

    private UsuarioData comprobarAdministrador() {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();
        if (!usuarioService.esAdministrador(usuarioLogueado.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos suficientes"
            );
        }
        return usuarioLogueado;
    }

    private UsuarioData comprobarGestionEquipo(Long idEquipo) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        if (!equipoService.puedeGestionarEquipo(idEquipo, usuarioLogueado.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos suficientes");
        }

        return usuarioLogueado;
    }

    @GetMapping("/equipos")
    public String listadoEquipos(Model model) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();

        List<Long> idsEquiposUsuario = equipoService.equiposUsuario(usuarioLogueado.getId())
                .stream()
                .map(EquipoData::getId)
                .collect(Collectors.toList());
        boolean puedeGestionarAlgunEquipo = usuarioLogueado.isAdministrador()
                || equipos.stream().anyMatch(e -> e.getCreadorId() != null && e.getCreadorId().equals(usuarioLogueado.getId()));

        model.addAttribute("puedeGestionarAlgunEquipo", puedeGestionarAlgunEquipo);
        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipos", equipos);
        model.addAttribute("idsEquiposUsuario", idsEquiposUsuario);
        return "listaEquipos";
    }

    @GetMapping("/equipos/nueva")
    public String formNuevoEquipo(Model model) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();
        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipoData", new EquipoData());

        return "formNuevoEquipo";
    }

    @PostMapping("/equipos/nueva")
    public String nuevoEquipo(@ModelAttribute EquipoData equipoData,
                              @RequestParam(value = "archivoImagen", required = false) MultipartFile archivoImagen,
                              Model model,
                              RedirectAttributes flash) {

        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        try {
            // Asegúrate de tener este método combinado en EquipoService
            equipoService.crearEquipo(equipoData.getNombre(), archivoImagen, usuarioLogueado.getId(),archivoImagen);
        } catch (EquipoServiceException e) {
            model.addAttribute("usuarioLogueado", usuarioLogueado);
            model.addAttribute("equipoData", equipoData);
            model.addAttribute("error", e.getMessage());
            return "formNuevoEquipo";
        }

        flash.addFlashAttribute("mensaje", "Equipo creado correctamente");
        return "redirect:/equipos";
    }

    @GetMapping("/equipos/{id}")
    public String descripcionEquipo(@PathVariable(value = "id") Long idEquipo, Model model) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        EquipoData equipo = equipoService.recuperarEquipo(idEquipo);
        List<UsuarioData> usuarios = equipoService.usuariosEquipo(idEquipo);

        boolean pertenece = usuarios.stream().anyMatch(usuario -> usuario.getId().equals(usuarioLogueado.getId()));
        boolean esCreador = equipo.getCreadorId() != null && equipo.getCreadorId().equals(usuarioLogueado.getId());
        boolean puedeGestionar = equipoService.puedeGestionarEquipo(idEquipo, usuarioLogueado.getId());

        model.addAttribute("esCreador", esCreador);
        model.addAttribute("puedeGestionar", puedeGestionar);
        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipo", equipo);
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("pertenece", pertenece);
        return "descripcionEquipo";
    }

    @PostMapping("/equipos/{id}/unirse")
    public String unirseEquipo(@PathVariable(value = "id") Long idEquipo, RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();
        try {
            equipoService.añadirUsuarioAEquipo(idEquipo, usuarioLogueado.getId());
            flash.addFlashAttribute("mensaje", "Te has unido al equipo correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{id}/salir")
    public String salirEquipo(@PathVariable(value = "id") Long idEquipo, RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();
        try {
            equipoService.eliminarUsuarioDeEquipo(idEquipo, usuarioLogueado.getId());
            flash.addFlashAttribute("mensaje", "Has dejado el equipo correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos";
    }

    @GetMapping("/equipos/{id}/editar")
    public String formEditarEquipo(@PathVariable(value = "id") Long idEquipo, Model model) {
        UsuarioData usuarioLogueado = comprobarGestionEquipo(idEquipo);

        EquipoData equipo = equipoService.recuperarEquipo(idEquipo);
        EquipoData equipoData = new EquipoData();
        equipoData.setId(equipo.getId());
        equipoData.setNombre(equipo.getNombre());
        equipoData.setImagen(equipo.getImagen());

        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipo", equipo);
        model.addAttribute("equipoData", equipoData);
        return "formEditarEquipo";
    }

    @PostMapping("/equipos/{id}/editar")
    public String editarEquipo(@PathVariable(value = "id") Long idEquipo,
                               @ModelAttribute EquipoData equipoData,
                               @RequestParam(value = "archivoImagen", required = false) MultipartFile archivoImagen,
                               @RequestParam(value = "eliminarImagen", required = false, defaultValue = "false") boolean eliminarImagen,
                               Model model,
                               RedirectAttributes flash) {

        UsuarioData usuarioLogueado = comprobarGestionEquipo(idEquipo);

        try {
            equipoService.renombrarEquipo(
                    idEquipo,
                    equipoData.getNombre(),
                    archivoImagen,
                    eliminarImagen
            );

            flash.addFlashAttribute("mensaje", "Equipo renombrado correctamente");
            return "redirect:/equipos";

        } catch (EquipoServiceException e) {
            EquipoData equipo = equipoService.recuperarEquipo(idEquipo);

            equipoData.setId(idEquipo);
            equipoData.setImagen(equipo.getImagen());

            model.addAttribute("usuarioLogueado", usuarioLogueado);
            model.addAttribute("equipo", equipo);
            model.addAttribute("equipoData", equipoData);
            model.addAttribute("error", e.getMessage());

            return "formEditarEquipo";
        }
    }

    @DeleteMapping("/equipos/{id}")
    @ResponseBody
    public String eliminarEquipo(@PathVariable(value = "id") Long idEquipo, RedirectAttributes flash) {
        comprobarGestionEquipo(idEquipo);
        try {
            equipoService.eliminarEquipo(idEquipo);
            flash.addFlashAttribute("mensaje", "Equipo eliminado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "";
    }

    @PostMapping("/equipos/{id}/miembros/{idUsuario}/expulsar")
    public String expulsarMiembro(@PathVariable Long id, @PathVariable Long idUsuario, RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarGestionEquipo(id);

        try {
            equipoService.expulsarUsuarioDeEquipo(id, idUsuario, usuarioLogueado.getId());
            flash.addFlashAttribute("mensaje", "Miembro expulsado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos/" + id;
    }
}
