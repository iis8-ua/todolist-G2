package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.dto.ProyectoData;
import madstodolist.dto.AnalisisPlanificacion;
import madstodolist.dto.ResumenPlanificador;
import madstodolist.dto.ResumenRetraso;
import madstodolist.dto.TareaData;
import madstodolist.dto.TareaPlanificadaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.service.CategoriaService;
import madstodolist.service.ProyectoService;
import madstodolist.service.ReajustePlanificadorService;
import madstodolist.service.SesionTrabajoService;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.TiempoFormatter;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.beans.PropertyEditorSupport;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class TareaController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ProyectoService proyectoService;

    @Autowired
    CategoriaService categoriaService;

    @Autowired
    madstodolist.service.EquipoService equipoService;

    @Autowired
    SesionTrabajoService sesionTrabajoService;

    @Autowired
    ReajustePlanificadorService reajustePlanificadorService;

    @Autowired
    ManagerUserSession managerUserSession;

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(Date.class, "fechaLimite", new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                if (text == null || text.trim().isEmpty()) {
                    setValue(null);
                    return;
                }
                try {
                    SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm");
                    formato.setLenient(false);
                    setValue(formato.parse(text.trim()));
                } catch (ParseException e) {
                    throw new IllegalArgumentException("Formato de fecha límite no válido", e);
                }
            }

            @Override
            public String getAsText() {
                Date fecha = (Date) getValue();
                if (fecha == null) {
                    return "";
                }
                return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm").format(fecha);
            }
        });
    }

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    private TareaData comprobarTareaDeUsuario(Long idTarea) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        return tarea;
    }

    @GetMapping("/usuarios/{id}/tareas/nueva")
    public String formNuevaTarea(@PathVariable(value = "id") Long idUsuario,
            @ModelAttribute TareaData tareaData, Model model,
            HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("colores", ColorTarea.values());
        model.addAttribute("categorias", categoriaService.listarPorUsuario(idUsuario));
        return "formNuevaTarea";
    }

    @PostMapping("/usuarios/{id}/tareas/nueva")
    public String nuevaTarea(@PathVariable(value = "id") Long idUsuario, @ModelAttribute TareaData tareaData,
            org.springframework.validation.BindingResult result, Model model, RedirectAttributes flash,
            HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        if (result.hasErrors()) {
            UsuarioData usuario = usuarioService.findById(idUsuario);
            model.addAttribute("usuario", usuario);
            model.addAttribute("usuarioLogueado", usuario);
            model.addAttribute("colores", ColorTarea.values());
            model.addAttribute("categorias", categoriaService.listarPorUsuario(idUsuario));
            model.addAttribute("errorFecha", "La fecha límite no tiene un formato válido (dd/mm/aaaa hh:mm).");
            return "formNuevaTarea";
        }

        try {
            tareaService.nuevaTareaUsuario(idUsuario, tareaData.getTitulo(), tareaData.getColor(),
                    tareaData.getFechaLimite(), tareaData.getDuracionMinutos(), tareaData.getCategoriaId());
        } catch (TareaServiceException e) {
            UsuarioData usuario = usuarioService.findById(idUsuario);
            model.addAttribute("usuario", usuario);
            model.addAttribute("usuarioLogueado", usuario);
            model.addAttribute("colores", ColorTarea.values());
            model.addAttribute("categorias", categoriaService.listarPorUsuario(idUsuario));
            model.addAttribute("error", e.getMessage());
            return "formNuevaTarea";
        }
        flash.addFlashAttribute("mensaje", "Tarea creada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value = "id") Long idUsuario,
                                @RequestParam(value = "estado", required = false) Estado estado,
                                @RequestParam(value = "prioridad", required = false) String prioridad,
                                @RequestParam(value = "orden", required = false) String orden,
                                @RequestParam(value = "categoriaId", required = false) Long categoriaId,
                                Model model,  HttpSession session){

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradas(idUsuario, estado, prioridad, orden, categoriaId);
        LocalDate hoy = LocalDate.now();
        List<TareaData> tareasHoy = tareaService.tareasDeHoy(idUsuario, hoy);
        tareas.removeAll(tareasHoy);

        int porcentaje = tareaService.porcentajeTareasCompletadas(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("tareas", tareas);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridad);
        model.addAttribute("ordenSeleccionado", orden);
        model.addAttribute("categoriaSeleccionada", categoriaId);
        model.addAttribute("categorias", categoriaService.listarPorUsuario(idUsuario));
        model.addAttribute("porcentaje", porcentaje);
        model.addAttribute("tareasHoy", tareasHoy);
        return "listaTareas";
    }

    @GetMapping("/usuarios/{id}/planificador")
    public String planificador(@PathVariable(value = "id") Long idUsuario,
            @RequestParam(value = "fecha", required = false) String fechaParam,
            Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        LocalDate fecha;
        try {
            fecha = (fechaParam == null || fechaParam.isEmpty())
                    ? LocalDate.now()
                    : LocalDate.parse(fechaParam);
        } catch (DateTimeParseException e) {
            fecha = LocalDate.now();
        }

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.tareasPlanificadasDia(idUsuario, fecha);
        ResumenPlanificador resumen = tareaService.resumenPlanificador(idUsuario, fecha);
        AnalisisPlanificacion analisis = tareaService.analizarPlanificacion(idUsuario, fecha);
        int tiempoRealDia = sesionTrabajoService.tiempoRealDia(idUsuario, fecha);
        ResumenRetraso retraso = new ResumenRetraso(0, 0);
        if (fecha.equals(LocalDate.now())) {
            retraso = reajustePlanificadorService.calcularRetraso(
                    idUsuario, fecha, LocalDateTime.now());
        }
        List<TareaPlanificadaData> desgloseTareas = tareas.stream()
                .map(tarea -> new TareaPlanificadaData(tarea,
                        sesionTrabajoService.tiempoRealTarea(tarea.getId())))
                .collect(Collectors.toList());
        List<TareaData> tareasDisponibles = tareaService.allTareasUsuario(idUsuario).stream()
                .filter(tarea -> !tarea.isArchivada())
                .filter(tarea -> tarea.getEstado() != Estado.DONE)
                .filter(tarea -> tarea.getFechaPlanificada() == null)
                .sorted(Comparator.comparing(TareaData::getTitulo, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());

        DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "ES"));
        String fechaTexto = formatoFecha.format(fecha);
        fechaTexto = Character.toUpperCase(fechaTexto.charAt(0)) + fechaTexto.substring(1);

        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaTexto", fechaTexto);
        model.addAttribute("fechaAnterior", fecha.minusDays(1));
        model.addAttribute("fechaSiguiente", fecha.plusDays(1));
        model.addAttribute("tareas", tareas);
        model.addAttribute("desgloseTareas", desgloseTareas);
        model.addAttribute("resumen", resumen);
        model.addAttribute("analisis", analisis);
        model.addAttribute("tareasDisponibles", tareasDisponibles);
        model.addAttribute("tiempoRealDia", tiempoRealDia);
        model.addAttribute("tiempoRealDiaTexto", TiempoFormatter.formatearMinutos(tiempoRealDia));
        model.addAttribute("retraso", retraso);
        return "planificador";
    }

    @PostMapping("/usuarios/{id}/planificador/planificar")
    public String planificarTarea(@PathVariable(value = "id") Long idUsuario,
            @RequestParam(value = "tareaId", required = false) Long tareaId,
            @RequestParam(value = "fecha", required = false) String fechaParam,
            @RequestParam(value = "hora", required = false) String horaParam,
            RedirectAttributes flash, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        try {
            if (tareaId == null) {
                throw new TareaServiceException("Debes seleccionar una tarea");
            }
            if (fechaParam == null || horaParam == null) {
                throw new TareaServiceException("Debes indicar fecha y hora");
            }

            LocalDate fecha = LocalDate.parse(fechaParam);
            LocalTime hora = LocalTime.parse(horaParam);
            Date fechaHora = Date.from(fecha.atTime(hora).atZone(ZoneId.systemDefault()).toInstant());

            TareaData tarea = tareaService.findById(tareaId);
            if (tarea == null || !idUsuario.equals(tarea.getUsuarioId())) {
                throw new TareaServiceException("No existe la tarea indicada");
            }

            UsuarioData usuario = usuarioService.findById(idUsuario);
            if (usuario != null) {
                int inicioJornada = usuario.getHoraInicioJornada().getHour() * 60
                        + usuario.getHoraInicioJornada().getMinute();
                int finJornada = usuario.getHoraFinJornada().getHour() * 60
                        + usuario.getHoraFinJornada().getMinute();
                int inicioTarea = hora.getHour() * 60 + hora.getMinute();
                int duracion = tarea.getDuracionMinutos() != null
                        ? tarea.getDuracionMinutos()
                        : 30;
                if (inicioTarea < inicioJornada || inicioTarea + duracion > finJornada) {
                    throw new TareaServiceException("La tarea no cabe en tu horario "
                            + usuario.getHoraInicioJornada() + "–"
                            + usuario.getHoraFinJornada());
                }
            }

            tareaService.planificarTarea(tareaId, fechaHora);
            flash.addFlashAttribute("mensaje", "Tarea añadida al plan");
            return "redirect:/usuarios/" + idUsuario + "/planificador?fecha=" + fecha;
        } catch (DateTimeParseException | TareaServiceException e) {
            flash.addFlashAttribute("error", "No se pudo planificar la tarea: " + e.getMessage());
            return "redirect:/usuarios/" + idUsuario + "/planificador";
        }
    }

    @PostMapping("/tareas/{id}/desplanificar")
    public String desplanificarTarea(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "fecha", required = false) String fechaParam,
            RedirectAttributes flash, HttpSession session) {

        TareaData tarea = comprobarTareaDeUsuario(idTarea);
        tareaService.desplanificarTarea(idTarea);
        flash.addFlashAttribute("mensaje", "Tarea quitada del plan");

        String sufijoFecha = (fechaParam == null || fechaParam.isEmpty()) ? "" : "?fecha=" + fechaParam;
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/planificador" + sufijoFecha;
    }

    @GetMapping("/tareas/{id}/editar")
    public String formEditaTarea(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
            Model model, HttpSession session) {

        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        UsuarioData usuarioLogueado = usuarioService.findById(tarea.getUsuarioId());

        model.addAttribute("usuarioLogueado", usuarioLogueado);
        model.addAttribute("tarea", tarea);
        model.addAttribute("colores", ColorTarea.values());
        model.addAttribute("proyectos", proyectoService.findAll());
        model.addAttribute("companerosEquipo", equipoService.companerosDeEquipo(tarea.getUsuarioId()));
        model.addAttribute("categorias", categoriaService.listarPorUsuario(tarea.getUsuarioId()));
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad());
        tareaData.setEstado(tarea.getEstado());
        tareaData.setColor(tarea.getColor());
        tareaData.setFechaLimite(tarea.getFechaLimite());
        tareaData.setDuracionMinutos(tarea.getDuracionMinutos());
        tareaData.setProyectoId(tarea.getProyecto() != null ? tarea.getProyecto().getId() : null);
        tareaData.setCategoriaId(tarea.getCategoriaId());
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
            org.springframework.validation.BindingResult result,
            @RequestParam(value = "proyectoNombre", required = false) String proyectoNombre,
            @RequestParam(value = "proyectoId", required = false) String proyectoId,
            @RequestParam(value = "nuevoProyectoNombre", required = false) String nuevoProyectoNombre,
            @RequestParam(value = "destinoId", required = false) Long destinoId,
            Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        if (result.hasErrors()) {
            UsuarioData usuarioLogueado = usuarioService.findById(tarea.getUsuarioId());
            model.addAttribute("usuarioLogueado", usuarioLogueado);
            model.addAttribute("tarea", tarea);
            model.addAttribute("colores", ColorTarea.values());
            model.addAttribute("proyectos", proyectoService.findAll());
            model.addAttribute("companerosEquipo", equipoService.companerosDeEquipo(tarea.getUsuarioId()));
            model.addAttribute("categorias", categoriaService.listarPorUsuario(tarea.getUsuarioId()));
            model.addAttribute("errorFecha", "La fecha límite no tiene un formato válido (dd/mm/aaaa hh:mm).");
            return "formEditarTarea";
        }

        try {
            tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad(), tareaData.getEstado(),
                    tareaData.getColor(), tareaData.getFechaLimite(), true,
                    tareaData.getDuracionMinutos(), true,
                    tareaData.getCategoriaId(), true);
        } catch (TareaServiceException e) {
            UsuarioData usuarioLogueado = usuarioService.findById(tarea.getUsuarioId());
            model.addAttribute("usuarioLogueado", usuarioLogueado);
            model.addAttribute("tarea", tarea);
            model.addAttribute("colores", ColorTarea.values());
            model.addAttribute("proyectos", proyectoService.findAll());
            model.addAttribute("companerosEquipo", equipoService.companerosDeEquipo(tarea.getUsuarioId()));
            model.addAttribute("categorias", categoriaService.listarPorUsuario(tarea.getUsuarioId()));
            model.addAttribute("error", e.getMessage());
            return "formEditarTarea";
        }

        if (proyectoNombre != null) {
            Long destinoProyectoId = null;
            String nombre = proyectoNombre.trim();
            if (!nombre.isEmpty()) {
                destinoProyectoId = proyectoService.findAll().stream()
                        .filter(proyecto -> proyecto.getNombre().equalsIgnoreCase(nombre))
                        .map(ProyectoData::getId)
                        .findFirst()
                        .orElse(null);
                if (destinoProyectoId == null) {
                    destinoProyectoId = proyectoService.crearProyectoConNombre(nombre).getId();
                }
            }
            proyectoService.moverTarea(idTarea, destinoProyectoId);
        } else if (proyectoId != null) {
            Long destinoProyectoId = null;
            if (nuevoProyectoNombre != null && !nuevoProyectoNombre.trim().isEmpty()) {
                ProyectoData nuevoProyecto = proyectoService.crearProyectoConNombre(nuevoProyectoNombre);
                destinoProyectoId = nuevoProyecto.getId();
            } else if ("__new__".equals(proyectoId)) {
                ProyectoData nuevoProyecto = proyectoService.crearProyectoConNombre(nuevoProyectoNombre);
                destinoProyectoId = nuevoProyecto.getId();
            } else if (!proyectoId.trim().isEmpty() && !"none".equals(proyectoId)) {
                destinoProyectoId = Long.valueOf(proyectoId);
            }
            proyectoService.moverTarea(idTarea, destinoProyectoId);
        }

        if (destinoId != null) {
            try {
                tareaService.asignarTarea(idTarea, tarea.getUsuarioId(), destinoId);
                flash.addFlashAttribute("mensaje", "Tarea modificada y asignada correctamente");
            } catch (TareaServiceException e) {
                flash.addFlashAttribute("error", e.getMessage());
            }
        } else {
            flash.addFlashAttribute("mensaje", "Tarea modificada correctamente");
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/estado")
    public String cambiaEstadoTarea(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "estado") Estado estado,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        tareaService.cambiaEstadoTarea(idTarea, estado);
        flash.addFlashAttribute("mensaje", "Estado de la tarea actualizado correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/destacar")
    public String destacarTarea(@PathVariable(value = "id") Long idTarea,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        tareaService.destacarTarea(idTarea, !tarea.isDestacada());
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/mover")
    public String moverTareaAProyecto(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "proyectoId", required = false) String proyectoId,
            @RequestParam(value = "nuevoProyectoNombre", required = false) String nuevoProyectoNombre,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        Long destinoId = null;
        if ("__new__".equals(proyectoId)) {
            ProyectoData nuevoProyecto = proyectoService.crearProyectoConNombre(nuevoProyectoNombre);
            destinoId = nuevoProyecto.getId();
        } else if (proyectoId != null && !proyectoId.trim().isEmpty() && !"none".equals(proyectoId)) {
            destinoId = Long.valueOf(proyectoId);
        }

        proyectoService.moverTarea(idTarea, destinoId);
        flash.addFlashAttribute("mensaje", "Tarea movida correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/tareas/{id}/asignar")
    public String asignarTarea(@PathVariable(value = "id") Long idTarea,
            @RequestParam(value = "destinoId", required = false) Long destinoId,
            RedirectAttributes flash, HttpSession session) {
        TareaData tarea = comprobarTareaDeUsuario(idTarea);

        try {
            tareaService.asignarTarea(idTarea, tarea.getUsuarioId(), destinoId);
            flash.addFlashAttribute("mensaje", "Tarea asignada correctamente");
        } catch (Exception e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @GetMapping("/usuarios/{id}/calendario")
    public String calendarioTareas(@PathVariable(value = "id") Long idUsuario,
            @RequestParam(value = "mes", required = false) String mesParam,
            Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        YearMonth mes;
        try {
            mes = (mesParam == null || mesParam.isEmpty()) ? YearMonth.now() : YearMonth.parse(mesParam);
        } catch (DateTimeParseException e) {
            mes = YearMonth.now();
        }

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuario(idUsuario);
        List<TareaData> tareasConFecha = new ArrayList<>();
        List<TareaData> tareasSinFecha = new ArrayList<>();

        for (TareaData tarea : tareas) {
            if (tarea.getFechaLimite() == null) {
                tareasSinFecha.add(tarea);
            } else {
                tareasConFecha.add(tarea);
            }
        }

        Map<LocalDate, List<TareaData>> tareasPorDia = new LinkedHashMap<>();
        LocalDate primerDia = mes.atDay(1);
        for (int i = 0; i < mes.lengthOfMonth(); i++) {
            tareasPorDia.put(primerDia.plusDays(i), new ArrayList<>());
        }

        boolean hayTareasEnMes = false;
        for (TareaData tarea : tareasConFecha) {
            LocalDate fecha = toLocalDate(tarea.getFechaLimite());
            if (YearMonth.from(fecha).equals(mes)) {
                tareasPorDia.get(fecha).add(tarea);
                hayTareasEnMes = true;
            }
        }

        Comparator<TareaData> comparador = Comparator
                .comparing((TareaData t) -> t.getPrioridad() == null ? 99 : t.getPrioridad().ordinal())
                .thenComparing(TareaData::getId, Comparator.nullsLast(Long::compareTo));
        for (List<TareaData> lista : tareasPorDia.values()) {
            lista.sort(comparador);
        }
        tareasSinFecha.sort(comparador);

        List<List<LocalDate>> semanas = new ArrayList<>();
        List<LocalDate> semanaActual = new ArrayList<>();
        int desplazamiento = primerDia.getDayOfWeek().getValue() - 1; // lunes=1
        for (int i = 0; i < desplazamiento; i++) {
            semanaActual.add(null);
        }
        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            semanaActual.add(mes.atDay(dia));
            if (semanaActual.size() == 7) {
                semanas.add(semanaActual);
                semanaActual = new ArrayList<>();
            }
        }
        if (!semanaActual.isEmpty()) {
            while (semanaActual.size() < 7) {
                semanaActual.add(null);
            }
            semanas.add(semanaActual);
        }

        DateTimeFormatter formatoTitulo = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "ES"));
        String tituloMes = formatoTitulo.format(mes.atDay(1));
        tituloMes = Character.toUpperCase(tituloMes.charAt(0)) + tituloMes.substring(1);

        model.addAttribute("usuario", usuario);
        model.addAttribute("usuarioLogueado", usuario);
        model.addAttribute("mes", mes);
        model.addAttribute("tituloMes", tituloMes);
        model.addAttribute("mesAnterior", mes.minusMonths(1));
        model.addAttribute("mesSiguiente", mes.plusMonths(1));
        model.addAttribute("mesActual", YearMonth.now());
        model.addAttribute("semanas", semanas);
        model.addAttribute("tareasPorDia", tareasPorDia);
        model.addAttribute("tareasSinFecha", tareasSinFecha);
        model.addAttribute("hayTareasEnMes", hayTareasEnMes);
        model.addAttribute("hoy", LocalDate.now());
        return "calendarioTareas";
    }

    private LocalDate toLocalDate(Date date) {
        return new java.util.Date(date.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseBody
    // La anotación @ResponseBody sirve para que la cadena devuelta sea la
    // resupuesta
    // de la petición HTTP, en lugar de una plantilla thymeleaf
    public String borrarTarea(@PathVariable(value = "id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        comprobarTareaDeUsuario(idTarea);

        tareaService.borraTarea(idTarea);
        return "";
    }
}
