package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.CategoriaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.CategoriaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CategoriaController {

    @Autowired
    private ManagerUserSession managerUserSession;
    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private CategoriaService categoriaService;

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    @GetMapping("/usuarios/{id}/categorias")
    public String listar(@PathVariable("id") Long idUsuario, Model model) {
        comprobarUsuarioLogeado(idUsuario);
        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("categorias", categoriaService.listarPorUsuario(idUsuario));
        model.addAttribute("coloresDisponibles", categoriaService.coloresDisponibles());
        model.addAttribute("categoriaNueva", new CategoriaData());
        return "listaCategorias";
    }

    @PostMapping("/usuarios/{id}/categorias")
    public String crear(@PathVariable("id") Long idUsuario,
                        @RequestParam("nombre") String nombre,
                        @RequestParam("color") String color,
                        RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        try {
            categoriaService.crear(idUsuario, nombre, color);
            flash.addFlashAttribute("mensaje", "Categoría creada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/categorias";
    }

    @GetMapping("/usuarios/{id}/categorias/{categoriaId}/editar")
    public String formEditar(@PathVariable("id") Long idUsuario,
                             @PathVariable("categoriaId") Long categoriaId,
                             Model model,
                             RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        CategoriaData categoria = categoriaService.findByIdAndUsuario(categoriaId, idUsuario);
        if (categoria == null) {
            flash.addFlashAttribute("error", "La categoría no existe o no tienes permiso para editarla");
            return "redirect:/usuarios/" + idUsuario + "/categorias";
        }
        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("categoria", categoria);
        model.addAttribute("coloresDisponibles", categoriaService.coloresDisponibles());
        return "formEditarCategoria";
    }

    @PostMapping("/usuarios/{id}/categorias/{categoriaId}/editar")
    public String editar(@PathVariable("id") Long idUsuario,
                         @PathVariable("categoriaId") Long categoriaId,
                         @RequestParam("nombre") String nombre,
                         @RequestParam("color") String color,
                         RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        try {
            categoriaService.editar(categoriaId, idUsuario, nombre, color);
            flash.addFlashAttribute("mensaje", "Categoría actualizada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/usuarios/" + idUsuario + "/categorias/" + categoriaId + "/editar";
        }
        return "redirect:/usuarios/" + idUsuario + "/categorias";
    }

    @PostMapping("/usuarios/{id}/categorias/{categoriaId}/eliminar")
    public String eliminar(@PathVariable("id") Long idUsuario,
                           @PathVariable("categoriaId") Long categoriaId,
                           RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        try {
            categoriaService.eliminar(categoriaId, idUsuario);
            flash.addFlashAttribute("mensaje", "Categoría eliminada. Las tareas asociadas han quedado sin categoría.");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/categorias";
    }
}
