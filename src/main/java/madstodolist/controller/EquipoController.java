package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.RolEquipo;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
public class EquipoController {

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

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
        List<EquipoData> misEquipos = equipos.stream()
                .filter(e -> idsEquiposUsuario.contains(e.getId()))
                .collect(Collectors.toList());

        List<EquipoData> equiposDisponibles = equipos.stream()
                .filter(e -> !idsEquiposUsuario.contains(e.getId()))
                .collect(Collectors.toList());

        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("misEquipos", misEquipos);
        model.addAttribute("equiposDisponibles", equiposDisponibles);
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
            equipoService.crearEquipo(equipoData.getNombre(), usuarioLogueado.getId(), archivoImagen);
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

        List<TareaData> tareasEquipo = pertenece
                ? tareaService.tareasEquipo(idEquipo, usuarioLogueado.getId())
                : java.util.Collections.emptyList();

        model.addAttribute("esCreador", esCreador);
        model.addAttribute("puedeGestionar", puedeGestionar);
        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipo", equipo);
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("pertenece", pertenece);
        model.addAttribute("tareasEquipo", tareasEquipo);
        model.addAttribute("rolesEquipo", equipoService.rolesEquipo(idEquipo));
        return "descripcionEquipo";
    }

    @GetMapping("/equipos/{id}/tareas/nueva")
    public String formNuevaTareaEquipo(@PathVariable(value = "id") Long idEquipo, Model model) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        if (!equipoService.perteneceAlEquipo(idEquipo, usuarioLogueado.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces al equipo");
        }

        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
        model.addAttribute("tareaData", new TareaData());
        return "formNuevaTareaEquipo";
    }

    @PostMapping("/equipos/{id}/tareas")
    public String nuevaTareaEquipo(@PathVariable(value = "id") Long idEquipo,
                                   @RequestParam("titulo") String titulo,
                                   Model model,
                                   RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        try {
            tareaService.nuevaTareaEquipo(idEquipo, usuarioLogueado.getId(), titulo);
            flash.addFlashAttribute("mensaje", "Tarea del equipo creada correctamente");
            return "redirect:/equipos/" + idEquipo;
        } catch (TareaServiceException e) {
            model.addAttribute("usuarioLogueado", usuarioLogueado);
            model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
            model.addAttribute("tareaData", new TareaData());
            model.addAttribute("error", e.getMessage());
            return "formNuevaTareaEquipo";
        }
    }

    @PostMapping("/equipos/{id}/tareas/{idTarea}/asignar")
    public String asignarTareaEquipo(@PathVariable(value = "id") Long idEquipo,
                                     @PathVariable(value = "idTarea") Long idTarea,
                                     @RequestParam(value = "destinoId", required = false) Long destinoId,
                                     RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarUsuarioLogeado();

        try {
            tareaService.asignarTareaEquipo(
                    idEquipo, idTarea, usuarioLogueado.getId(), destinoId);
            flash.addFlashAttribute("mensaje", "Tarea asignada correctamente");
        } catch (TareaServiceException | EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos/" + idEquipo;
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

    @PostMapping("/equipos/{id}/miembros/{idUsuario}/rol")
    public String cambiarRolMiembro(@PathVariable Long id, @PathVariable Long idUsuario, @RequestParam RolEquipo rol, RedirectAttributes flash) {
        UsuarioData usuarioLogueado = comprobarGestionEquipo(id);

        try {
            equipoService.cambiarRolEquipo(id, idUsuario, rol, usuarioLogueado.getId());
            flash.addFlashAttribute("mensaje", "Rol actualizado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos/" + id;
    }
}
