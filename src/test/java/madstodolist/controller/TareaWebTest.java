package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.ProyectoData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.model.Prioridad;
import madstodolist.model.TipoSesion;
import madstodolist.service.ProyectoService;
import madstodolist.service.SesionTrabajoService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaWebTest {

    @Autowired
    private MockMvc mockMvc;

    // Declaramos los servicios como Autowired
    @Autowired
    private TareaService tareaService;

    @Autowired
    private SesionTrabajoService sesionTrabajoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProyectoService proyectoService;

    @Autowired
    private madstodolist.service.EquipoService equipoService;

    @MockBean
    private ManagerUserSession managerUserSession;

    // Método para inicializar los datos de prueba en la BD
    // Devuelve un mapa con los identificadores del usuario y de la primera tarea añadida

    Map<String, Long> addUsuarioTareasBD() {
        // Añadimos un usuario a la base de datos
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        // Y añadimos dos tareas asociadas a ese usuario
        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        tareaService.nuevaTareaUsuario(usuario.getId(), "Renovar DNI");

        // Devolvemos los ids del usuario y de la primera tarea añadida
        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuario.getId());
        ids.put("tareaId", tarea1.getId());
        return ids;

    }

    @Test
    public void listaTareas() throws Exception {
        // GIVEN
        // Un usuario con dos tareas en la BD
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        // Moqueamos el método usuarioLogeado para que devuelva el usuario 1L,
        // el mismo que se está usando en la petición. De esta forma evitamos
        // que salte la excepción de que el usuario que está haciendo la
        // petición no está logeado.
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // se realiza la petición GET al listado de tareas del usuario,
        // el HTML devuelto contiene las descripciones de sus tareas.

        String url = "/usuarios/" + usuarioId.toString() + "/tareas";

        this.mockMvc.perform(get(url))
                .andExpect((content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Renovar DNI")
                ))));
    }

    @Test
    public void getNuevaTareaDevuelveForm() throws Exception {
        // GIVEN
        // Un usuario con dos tareas en la BD
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        // Ver el comentario en el primer test
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // si ejecutamos una petición GET para crear una nueva tarea de un usuario,
        // el HTML resultante contiene un formulario y la ruta con
        // la acción para crear la nueva tarea.

        String urlPeticion = "/usuarios/" + usuarioId.toString() + "/tareas/nueva";
        String urlAction = "action=\"/usuarios/" + usuarioId.toString() + "/tareas/nueva\"";

        this.mockMvc.perform(get(urlPeticion))
                .andExpect((content().string(allOf(
                        containsString("form method=\"post\""),
                        containsString(urlAction)
                ))));
    }

    @Test
    public void postNuevaTareaDevuelveRedirectYAñadeTarea() throws Exception {
        // GIVEN
        // Un usuario con dos tareas en la BD
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        // Ver el comentario en el primer test
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // realizamos la petición POST para añadir una nueva tarea,
        // el estado HTTP que se devuelve es un REDIRECT al listado
        // de tareas.

        String urlPost = "/usuarios/" + usuarioId.toString() + "/tareas/nueva";
        String urlRedirect = "/usuarios/" + usuarioId.toString() + "/tareas";

        this.mockMvc.perform(post(urlPost)
                        .param("titulo", "Estudiar examen MADS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect));

        // y si después consultamos el listado de tareas con una petición
        // GET el HTML contiene la tarea añadida.

        this.mockMvc.perform(get(urlRedirect))
                .andExpect((content().string(containsString("Estudiar examen MADS"))));
    }

    @Test
    public void deleteTareaDevuelveOKyBorraTarea() throws Exception {
        // GIVEN
        // Un usuario con dos tareas en la BD
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        // Ver el comentario en el primer test
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // realizamos la petición DELETE para borrar una tarea,
        // se devuelve el estado HTTP que se devuelve es OK,

        String urlDelete = "/tareas/" + tareaLavarCocheId.toString();

        this.mockMvc.perform(delete(urlDelete))
                .andExpect(status().isOk());

        // y cuando se pide un listado de tareas del usuario, la tarea borrada ya no aparece.

        String urlListado = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlListado))
                .andExpect(content().string(
                        allOf(not(containsString("Lavar coche")),
                                containsString("Renovar DNI"))));
    }

    @Test
    public void editarTareaActualizaLaTarea() throws Exception {
        // GIVEN
        // Un usuario con dos tareas en la BD
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        // Ver el comentario en el primer test
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // realizamos una petición POST al endpoint para editar una tarea

        String urlEditar = "/tareas/" + tareaLavarCocheId + "/editar";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(post(urlEditar)
                        .param("titulo", "Limpiar cristales coche"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect));

        // Y si realizamos un listado de las tareas del usuario
        // ha cambiado el título de la tarea modificada

        String urlListado = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlListado))
                .andExpect(content().string(containsString("Limpiar cristales coche")));
    }

    @Test
    public void tareaNuevaApareceConEstadoTodoEnListado() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Estudiar MADS"))
                .andExpect(status().is3xxRedirection());

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Estudiar MADS"))
                .findFirst().orElse(null);

        assertThat(tarea.getEstado()).isEqualTo(Estado.TODO);
    }

    @Test
    public void formEditarTareaMuestraSelectorDeEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId") + "/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("formEditarTarea"))
                .andExpect(content().string(allOf(
                        containsString("name=\"estado\""),
                        containsString("value=\"TODO\""),
                        containsString("value=\"IN_PROGRESS\""),
                        containsString("value=\"DONE\""))));
    }

    @Test
    public void editarTareaGuardaEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "IN_PROGRESS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.IN_PROGRESS);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("En progreso")));
    }

    @Test
    public void cambiarEstadoDesdeListado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/estado")
                        .param("estado", "DONE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        assertThat(tareaService.findById(tareaId).getEstado()).isEqualTo(Estado.DONE);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("Terminada")));
    }

    @Test
    public void listadoMuestraProyectoDeCadaTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto MADS");
        proyectoService.moverTarea(ids.get("tareaId"), proyecto.getId());

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Proyecto MADS"),
                        containsString("Sin proyecto"))));
    }

    @Test
    public void listadoMuestraBadgeDeEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("estado-todo"),
                        containsString("estado-done"),
                        containsString("Por hacer"),
                        containsString("Terminada"))));
    }

    @Test
    public void filtrarTareasPorEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas").param("estado", "DONE"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        not(containsString("Renovar DNI")))));
    }

    @Test
    public void filtrarTodasMuestraTodas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Renovar DNI"),
                        containsString("Todas"),
                        containsString("Por hacer"),
                        containsString("En progreso"),
                        containsString("Terminada"))));
    }

    @Test
    public void formNuevaTareaMuestraSelectorDeColor() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevaTarea"))
                .andExpect(content().string(allOf(
                        containsString("name=\"color\""),
                        containsString("Sin color"),
                        containsString("value=\"ROJO\""),
                        containsString("value=\"NARANJA\""),
                        containsString("value=\"AMARILLO\""),
                        containsString("value=\"VERDE\""),
                        containsString("value=\"AZUL\""),
                        containsString("value=\"MORADO\""))));
    }

    @Test
    public void formEditarTareaMuestraSelectorDeColor() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/tareas/" + ids.get("tareaId") + "/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("formEditarTarea"))
                .andExpect(content().string(allOf(
                        containsString("name=\"color\""),
                        containsString("Sin color"),
                        containsString("value=\"AZUL\""),
                        containsString("value=\"MORADO\""))));
    }

    @Test
    public void crearTareaConColorSeMuestraEnListado() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea azul")
                        .param("color", "AZUL"))
                .andExpect(status().is3xxRedirection());

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Tarea azul"))
                .findFirst().orElse(null);
        assertThat(tarea.getColor()).isEqualTo(ColorTarea.AZUL);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Tarea azul"),
                        containsString("color-azul"))));
    }

    @Test
    public void editarTareaGuardaColor() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("color", "VERDE"))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).getColor()).isEqualTo(ColorTarea.VERDE);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("color-verde")));
    }

    @Test
    public void editarTareaQuitaColor() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.TODO, ColorTarea.VERDE);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("color-verde")));

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("color", ""))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).getColor()).isNull();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(not(containsString("color-verde"))));
    }

    @Test
    public void tareaSinColorMuestraAspectoPorDefecto() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        this.mockMvc.perform(get("/usuarios/" + ids.get("usuarioId") + "/tareas"))
                .andExpect(content().string(not(containsString("color-dot"))));
    }

    @Test
    public void colorSeMantieneAlRecargar() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea morada", ColorTarea.MORADO);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("color-morado")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("color-morado")));
    }

    private Date fecha(int anio, int mes, int dia) {
        return Date.from(LocalDate.of(anio, mes, dia).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private Date fechaHora(int anio, int mes, int dia, int hora, int minuto) {
        return Date.from(LocalDateTime.of(anio, mes, dia, hora, minuto)
                .atZone(ZoneId.systemDefault()).toInstant());
    }

    private String celdaDia(String html, int dia) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?s)<td[^>]*calendario-dia[^>]*>\\s*<span class=\"calendario-numero\">"
                        + dia + "</span>(.*?)</td>")
                .matcher(html);
        return matcher.find() ? matcher.group(1) : null;
    }

    @Test
    public void formNuevaTareaMuestraCampoFecha() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("name=\"fechaLimite\""),
                        containsString("type=\"datetime-local\""))));
    }

    @Test
    public void crearTareaConFechaLaMuestraEnListadoYCalendario() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Entrega con fecha")
                        .param("fechaLimite", "2026-12-15T10:30"))
                .andExpect(status().is3xxRedirection());

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Entrega con fecha"))
                .findFirst().orElse(null);
        assertThat(tarea.getFechaLimite()).isNotNull();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("15/12/2026 10:30")));

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(view().name("calendarioTareas"))
                .andExpect(content().string(allOf(
                        containsString("Entrega con fecha"),
                        containsString("Tareas sin fecha"))))
                .andReturn().getResponse().getContentAsString();

        assertThat(celdaDia(html, 15)).contains("Entrega con fecha");
    }

    @Test
    public void calendarioMuestraTareasDelMesYLasQueNoTienenFecha() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea de diciembre", null, fecha(2026, 12, 3));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tarea de diciembre"),
                        containsString("Lavar coche"),
                        containsString("Renovar DNI"))))
                .andReturn().getResponse().getContentAsString();

        assertThat(celdaDia(html, 3)).contains("Tarea de diciembre");
        assertThat(html).contains("Tareas sin fecha");
    }

    @Test
    public void calendarioNavegaEntreMesesYNoMuestraOtrosMeses() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea de diciembre", null, fecha(2026, 12, 3));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2027-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("No hay tareas en este periodo."),
                        not(containsString("Tarea de diciembre")),
                        containsString("Mes anterior"),
                        containsString("Mes siguiente"),
                        containsString("Mes actual"))));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-11"))
                .andExpect(content().string(allOf(
                        containsString("No hay tareas en este periodo."),
                        not(containsString("Tarea de diciembre")))));
    }

    @Test
    public void calendarioSoloMuestraTareasDelUsuario() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        UsuarioData otroUsuario = new UsuarioData();
        otroUsuario.setEmail("otro@ua");
        otroUsuario.setPassword("123");
        otroUsuario = usuarioService.registrar(otroUsuario);
        tareaService.nuevaTareaUsuario(otroUsuario.getId(), "Tarea privada de otro", null, fecha(2026, 12, 5));

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Tarea privada de otro"))));
    }

    @Test
    public void calendarioDeOtroUsuarioNoEsAccesible() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        UsuarioData otroUsuario = new UsuarioData();
        otroUsuario.setEmail("otro@ua");
        otroUsuario.setPassword("123");
        otroUsuario = usuarioService.registrar(otroUsuario);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + otroUsuario.getId() + "/calendario"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void editarTareaMueveYQuitaLaFechaDelCalendario() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea que se mueve", null, fecha(2026, 12, 10));
        Long tareaMueveId = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Tarea que se mueve"))
                .findFirst().get().getId();

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaMueveId + "/editar")
                        .param("titulo", "Tarea que se mueve")
                        .param("estado", "TODO")
                        .param("fechaLimite", "2026-12-20T09:00"))
                .andExpect(status().is3xxRedirection());

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-12"))
                .andReturn().getResponse().getContentAsString();

        assertThat(celdaDia(html, 10)).doesNotContain("Tarea que se mueve");
        assertThat(celdaDia(html, 20)).contains("Tarea que se mueve");

        this.mockMvc.perform(post("/tareas/" + tareaMueveId + "/editar")
                        .param("titulo", "Tarea que se mueve")
                        .param("estado", "TODO")
                        .param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection());

        String htmlSinFecha = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/calendario")
                        .param("mes", "2026-12"))
                .andReturn().getResponse().getContentAsString();

        assertThat(celdaDia(htmlSinFecha, 20)).doesNotContain("Tarea que se mueve");
        assertThat(tareaService.findById(tareaMueveId).getFechaLimite()).isNull();
    }

    @Test
    public void fechaInvalidaMuestraErrorClaro() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea con fecha inválida")
                        .param("fechaLimite", "31-12-2026T10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevaTarea"))
                .andExpect(content().string(containsString("formato válido")));

        assertThat(tareaService.allTareasUsuario(usuarioId).stream()
                .noneMatch(t -> t.getTitulo().equals("Tarea con fecha inválida"))).isTrue();
    }

    @Test
    public void fechaInvalidaAlEditarMuestraErrorClaro() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("fechaLimite", "2026-13-40T10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("formEditarTarea"))
                .andExpect(content().string(containsString("formato válido")));
    }

    @Test
    public void formEditarTareaMuestraFechaEnFormatoDatetimeLocal() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, Estado.TODO, null,
                fechaHora(LocalDate.of(2026, 12, 20), 9, 0), true, null, true);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-20T09:00\"")));
    }

    @Test
    public void nuevaTareaSinFechaLimiteSeCreaCorrectamente() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea sin fecha")
                        .param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Tarea sin fecha"))
                .findFirst().orElse(null);
        assertThat(tarea).isNotNull();
        assertThat(tarea.getFechaLimite()).isNull();
    }

    @Test
    public void editarTareaSinFechaLimiteNoMuestraErrorDeFormato() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("fechaLimite", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        assertThat(tareaService.findById(tareaId).getFechaLimite()).isNull();
    }

    @Test
    public void listadoFiltraPorPrioridad() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        TareaData alta = tareaService.nuevaTareaUsuario(usuarioId, "Tarea alta");
        tareaService.modificaTarea(alta.getId(), "Tarea alta", Prioridad.ALTO, Estado.TODO, null);

        TareaData baja = tareaService.nuevaTareaUsuario(usuarioId, "Tarea baja");
        tareaService.modificaTarea(baja.getId(), "Tarea baja", Prioridad.BAJO, Estado.TODO, null);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")
                        .param("prioridad", "ALTO"))
                .andExpect(content().string(containsString("Tarea alta")))
                .andExpect(content().string(not(containsString("Tarea baja"))));
    }

    @Test
    public void listadoOrdenaPorTitulo() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        tareaService.nuevaTareaUsuario(usuarioId, "Zeta");
        tareaService.nuevaTareaUsuario(usuarioId, "Alfa");

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")
                        .param("orden", "TITULO")).andReturn().getResponse().getContentAsString();

        assertThat(html.indexOf("Alfa")).isLessThan(html.indexOf("Zeta"));
    }

    @Test
    public void listadoCombinaEstadoYPrioridad() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea combinada");
        tareaService.modificaTarea(tarea.getId(), "Tarea combinada", Prioridad.ALTO, Estado.IN_PROGRESS, null);

        TareaData baja = tareaService.nuevaTareaUsuario(usuarioId, "Baja en progreso");
        tareaService.modificaTarea(baja.getId(), "Baja en progreso", Prioridad.BAJO, Estado.IN_PROGRESS, null);

        TareaData pendiente = tareaService.nuevaTareaUsuario(usuarioId, "Pendiente alta");
        tareaService.modificaTarea(pendiente.getId(), "Pendiente alta", Prioridad.ALTO, Estado.TODO, null);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")
                        .param("estado", "IN_PROGRESS")
                        .param("prioridad", "ALTO"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tarea combinada")))
                .andExpect(content().string(not(containsString("Baja en progreso"))))
                .andExpect(content().string(not(containsString("Pendiente alta"))));
    }
  
    @Test
    public void listadoMuestraBarraDeProgresoYCambiaDeColorSegunElPorcentaje() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("role=\"progressbar\""),
                        containsString("bg-danger"),
                        containsString("width: 0%"),
                        containsString(">0%</span>"))));

        tareaService.cambiaEstadoTarea(ids.get("tareaId"), Estado.DONE);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("bg-warning"),
                        containsString("width: 50%"),
                        containsString(">50%</span>"))));

        tareaService.cambiaEstadoTarea(tareaService.allTareasUsuario(usuarioId).get(1).getId(), Estado.DONE);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("bg-success"),
                        containsString("width: 100%"),
                        containsString(">100%</span>"))));
    }

    @Test
    public void listadoSinTareasMuestraProgresoAlCien() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("sin-tareas@ua");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("bg-success"),
                        containsString(">100%</span>"))));
    }

    @Test
    public void listadoMuestraFechaYHora() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea con hora", null, fechaHora(2026, 12, 15, 14, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Tarea con hora"),
                        containsString("15/12/2026 14:30"))));
    }

    @Test
    public void tareaVencidaSeMuestraMarcada() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea pasada", null, fechaHora(2020, 1, 1, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Tarea pasada"),
                        containsString("Vencida"))));
    }

    @Test
    public void tareaFuturaNoSeMuestraVencida() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea futura", null, fechaHora(2099, 1, 1, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(not(containsString("Vencida"))));
    }

    @Test
    public void tareaFinalizadaConFechaPasadaNoSeMuestraVencida() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea pasada terminada", null,
                fechaHora(2020, 1, 1, 10, 0));
        tareaService.cambiaEstadoTarea(tarea.getId(), Estado.DONE);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(not(containsString("Vencida"))));
    }

    @Test
    public void detalleMuestraFechaYVencida() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea pasada", null,
                fechaHora(2020, 1, 1, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tarea.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("01/01/2020 10:00"),
                        containsString("Vencida"))));
    }

    @Test
    public void listadoMuestraOpcionOrdenarPorVencimiento() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("value=\"VENCIMIENTO\"")));
    }

    @Test
    public void fechaLimiteSeMantieneAlRecargar() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea persistente", null, fechaHora(2026, 12, 15, 14, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("15/12/2026 14:30")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("15/12/2026 14:30")));
    }

    @Test
    public void listadoMuestraBotonParaDestacarCadaTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        Long tarea1Id = ids.get("tareaId");
        Long tarea2Id = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> !t.getId().equals(tarea1Id))
                .findFirst().get().getId();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("/tareas/" + tarea1Id + "/destacar"),
                        containsString("/tareas/" + tarea2Id + "/destacar"))));
    }

    @Test
    public void formEditarTareaMuestraProyectoYMiembroAsignado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria@ua");
        maria.setPassword("123");
        maria.setNombre("María");
        Long mariaId = usuarioService.registrar(maria).getId();
        Long equipoId = equipoService.crearEquipo("Equipo Web", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto Web");
        proyectoService.moverTarea(tareaId, proyecto.getId());

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId + "/editar"))
                .andExpect(status().isOk())
                .andExpect(view().name("formEditarTarea"))
                .andExpect(content().string(allOf(
                        containsString("name=\"proyectoNombre\""),
                        containsString("list=\"proyectosDisponibles\""),
                        containsString("Proyecto Web"),
                        containsString("name=\"destinoId\""),
                        containsString("María"),
                        containsString("maria@ua"))));
    }

    @Test
    public void editarTareaPermiteMoverProyectoYAsignarMiembro() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria-edit@ua");
        maria.setPassword("123");
        maria.setNombre("María");
        Long mariaId = usuarioService.registrar(maria).getId();
        Long equipoId = equipoService.crearEquipo("Equipo Editar", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        ProyectoData proyecto = proyectoService.crearProyectoConNombre("Proyecto Editado");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("proyectoNombre", proyecto.getNombre())
                        .param("destinoId", String.valueOf(mariaId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        TareaData tarea = tareaService.findById(tareaId);
        assertThat(tarea.getUsuarioId()).isEqualTo(mariaId);
        assertThat(tarea.getProyecto()).isNotNull();
        assertThat(tarea.getProyecto().getNombre()).isEqualTo("Proyecto Editado");
    }

    @Test
    public void editarTareaCreaProyectoSiElNombreNoExiste() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("proyectoNombre", "Proyecto Nuevo"))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).getProyecto()).isNotNull();
        assertThat(tareaService.findById(tareaId).getProyecto().getNombre()).isEqualTo("Proyecto Nuevo");
    }

    @Test
    public void postAsignarTareaCambiaResponsable() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria2@ua");
        maria.setPassword("123");
        maria.setNombre("María");
        Long mariaId = usuarioService.registrar(maria).getId();
        Long equipoId = equipoService.crearEquipo("Equipo Asignar", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/asignar")
                        .param("destinoId", String.valueOf(mariaId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        assertThat(tareaService.findById(tareaId).getUsuarioId()).isEqualTo(mariaId);
        // El usuario de prueba no tiene nombre; se usa el email como nombre visible
        assertThat(tareaService.findById(tareaId).getAsignadaPorNombre()).isEqualTo("user@ua");
    }

    @Test
    public void postAsignarTareaAUsuarioSinEquipoComunMuestraError() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro@ua");
        otro.setPassword("123");
        Long otroId = usuarioService.registrar(otro).getId();

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/asignar")
                        .param("destinoId", String.valueOf(otroId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("equipo")));

        assertThat(tareaService.findById(tareaId).getUsuarioId()).isEqualTo(usuarioId);
    }

    @Test
    public void postAsignarTareaPorNoResponsableDaForbidden() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        UsuarioData maria = new UsuarioData();
        maria.setEmail("maria3@ua");
        maria.setPassword("123");
        Long mariaId = usuarioService.registrar(maria).getId();
        Long equipoId = equipoService.crearEquipo("Equipo F", usuarioId).getId();
        equipoService.añadirUsuarioAEquipo(equipoId, mariaId);

        when(managerUserSession.usuarioLogeado()).thenReturn(mariaId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/asignar")
                        .param("destinoId", String.valueOf(usuarioId)))
                .andExpect(status().isUnauthorized());
    }
    private Date fechaHora(LocalDate dia, int hora, int minuto) {
        return Date.from(dia.atTime(hora, minuto).atZone(ZoneId.systemDefault()).toInstant());
    }

    private String seccionHoy(String html) {
        int inicio = html.indexOf("id=\"seccion-hoy\"");
        int fin = html.indexOf("</section>", inicio);
        return html.substring(inicio, fin);
    }

    @Test
    public void listadoHoyNoMuestraAyerMananaNiSinFecha() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        LocalDate hoy = LocalDate.now();
        tareaService.nuevaTareaUsuario(usuarioId, "Hoy", null, fechaHora(hoy, 10, 0));
        tareaService.nuevaTareaUsuario(usuarioId, "Ayer", null, fechaHora(hoy.minusDays(1), 10, 0));
        tareaService.nuevaTareaUsuario(usuarioId, "Mañana", null, fechaHora(hoy.plusDays(1), 10, 0));
        tareaService.nuevaTareaUsuario(usuarioId, "Sin fecha", null, null);

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")).andReturn().getResponse().getContentAsString();

        String hoyHtml = seccionHoy(html);
        assertThat(hoyHtml).contains("Hoy");
        assertThat(hoyHtml).doesNotContain("Ayer");
        assertThat(hoyHtml).doesNotContain("Mañana");
        assertThat(hoyHtml).doesNotContain("Sin fecha");
    }
    @Test
    public void listadoHoyMuestraMensajeSiNoHayTareasDeHoy() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        tareaService.nuevaTareaUsuario(usuarioId, "Mañana", null, fechaHora(LocalDate.now().plusDays(1), 10, 0));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas")).andExpect(content().string(containsString("No tienes tareas para hoy")));
    }

    @Test
    public void formNuevaTareaMuestraDuracionLibre() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevaTarea"))
                .andExpect(content().string(allOf(
                        containsString("name=\"duracionMinutos\""),
                        containsString("type=\"number\""),
                        containsString("min=\"1\""),
                        containsString("max=\"1440\""),
                        containsString("Sin duración"))));
    }

    @Test
    public void crearTareaConDuracion() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea con duración")
                        .param("duracionMinutos", "90"))
                .andExpect(status().is3xxRedirection());

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Tarea con duración"))
                .findFirst().orElse(null);
        assertThat(tarea.getDuracionMinutos()).isEqualTo(90);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Tarea con duración"),
                        containsString("1 h 30 min"))));
    }

    @Test
    public void crearTareaSinDuracion() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea sin duración"))
                .andExpect(status().is3xxRedirection());

        TareaData tarea = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> t.getTitulo().equals("Tarea sin duración"))
                .findFirst().orElse(null);
        assertThat(tarea.getDuracionMinutos()).isNull();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("Sin duración")));
    }

    @Test
    public void editarTareaCambiaDuracion() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 60, true);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("duracionMinutos", "120"))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).getDuracionMinutos()).isEqualTo(120);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("2 h")));
    }

    @Test
    public void editarTareaQuitaDuracion() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 60, true);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Lavar coche")
                        .param("estado", "TODO")
                        .param("duracionMinutos", ""))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).getDuracionMinutos()).isNull();

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("Sin duración")));
    }

    @Test
    public void detalleMuestraDuracion() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 90, true);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/tareas/" + tareaId))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Duración estimada"),
                        containsString("1 h 30 min"))));
    }

    @Test
    public void duracionSeMantieneAlRecargar() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 90, true);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("1 h 30 min")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("1 h 30 min")));
    }

    @Test
    public void planificadorMuestraLasTareasDelDia() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 9, 10, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(view().name("planificador"))
                .andExpect(model().attributeExists("tareas", "resumen", "fecha"))
                .andExpect(content().string(containsString("Lavar coche")));
    }

    @Test
    public void postPlanificarTareaAsignaFechaYHoraYRedirige() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/planificar")
                        .param("tareaId", tareaId.toString())
                        .param("fecha", "2026-12-09")
                        .param("hora", "10:30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/planificador?fecha=2026-12-09"));

        assertThat(tareaService.findById(tareaId).getFechaPlanificada()).isNotNull();
        assertThat(tareaService.tareasPlanificadasDia(usuarioId, LocalDate.of(2026, 12, 9)))
                .extracting(TareaData::getTitulo)
                .contains("Lavar coche");
    }

    @Test
    public void postPlanificarTareaAntesDelHorarioMuestraErrorYNoLaPlanifica() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Demasiado pronto", null, null, 60);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/planificar")
                        .param("tareaId", tarea.getId().toString())
                        .param("fecha", "2026-12-09")
                        .param("hora", "07:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("horario")));

        assertThat(tareaService.findById(tarea.getId()).getFechaPlanificada()).isNull();
    }

    @Test
    public void postPlanificarTareaQueTerminaFueraDeHorarioMuestraError() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Demasiado tarde", null, null, 60);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/planificar")
                        .param("tareaId", tarea.getId().toString())
                        .param("fecha", "2026-12-09")
                        .param("hora", "21:30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("horario")));

        assertThat(tareaService.findById(tarea.getId()).getFechaPlanificada()).isNull();
    }

    @Test
    public void postDesplanificarTareaQuitaLaFechaYRedirige() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 9, 10, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/desplanificar")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/planificador?fecha=2026-12-09"));

        assertThat(tareaService.findById(tareaId).getFechaPlanificada()).isNull();
    }

    @Test
    public void planificadorMuestraMenuTotalesProgresoYOrden() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1 = ids.get("tareaId");
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "Otra tarea", null, null, 60);
        tareaService.modificaTarea(tarea1, "Lavar coche", null, null, null, null, false, 30, true);
        tareaService.planificarTarea(tarea1, fechaHora(2026, 12, 9, 10, 30));
        tareaService.planificarTarea(tarea2.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.cambiaEstadoTarea(tarea2.getId(), Estado.DONE);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Planificado:"),
                        containsString("90"),
                        containsString("Completado:"),
                        containsString("60"),
                        containsString("Restante:"),
                        containsString("30 min"),
                        containsString("Jornada:"),
                        containsString("08:00–22:00"),
                        containsString("Libre:"),
                        containsString("750 min"),
                        containsString("Cabe en tu jornada"),
                        containsString("66%"),
                        stringContainsInOrder(java.util.Arrays.asList("Otra tarea", "Lavar coche"))
                )));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(containsString("Planificador")));
    }

    @Test
    public void planificadorMuestraExcedidoCuandoNoCabeEnLaJornada() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        usuarioService.actualizarHorario(usuarioId, LocalTime.of(9, 0), LocalTime.of(18, 0));

        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea larga", null, null, 600);
        TareaData tarea2 = tareaService.nuevaTareaUsuario(usuarioId, "Tarea extra", null, null, 300);
        tareaService.planificarTarea(tarea1.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.planificarTarea(tarea2.getId(), fechaHora(2026, 12, 9, 10, 0));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Jornada:"),
                        containsString("09:00–18:00"),
                        containsString("Te pasas:"),
                        containsString("360 min"),
                        containsString("No cabe en tu jornada")
                )));
    }

    @Test
    public void planificadorMuestraSolapamientosYFueraDeHorario() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        TareaData antes = tareaService.nuevaTareaUsuario(usuarioId, "Antes", null, null, 60);
        TareaData primera = tareaService.nuevaTareaUsuario(usuarioId, "Primera", null, null, 60);
        TareaData segunda = tareaService.nuevaTareaUsuario(usuarioId, "Segunda", null, null, 60);
        TareaData solapada = tareaService.nuevaTareaUsuario(usuarioId, "Solapada", null, null, 60);
        TareaData despues = tareaService.nuevaTareaUsuario(usuarioId, "Después", null, null, 60);

        tareaService.planificarTarea(antes.getId(), fechaHora(2026, 12, 9, 7, 0));
        tareaService.planificarTarea(primera.getId(), fechaHora(2026, 12, 9, 8, 0));
        tareaService.planificarTarea(segunda.getId(), fechaHora(2026, 12, 9, 9, 0));
        tareaService.planificarTarea(solapada.getId(), fechaHora(2026, 12, 9, 9, 30));
        tareaService.planificarTarea(despues.getId(), fechaHora(2026, 12, 9, 21, 30));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("No cabe en tu jornada"),
                        containsString("1 solapamiento"),
                        containsString("2 tareas fuera de horario")
                )));
    }

    @Test
    public void planificacionSeMantieneAlRecargarYSeFiltraPorDia() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/planificador/planificar")
                        .param("tareaId", tareaId.toString())
                        .param("fecha", "2026-12-09")
                        .param("hora", "10:30"))
                .andExpect(status().is3xxRedirection());

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-10"))
                .andExpect(content().string(not(containsString("Lavar coche"))));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(containsString("Lavar coche")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-09"))
                .andExpect(content().string(containsString("Lavar coche")));
    }

    @Test
    public void planificadorMuestraDesglosePorTareaYProgresoEnMinutos() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 60, true);
        tareaService.planificarTarea(tareaId, fechaHora(2026, 12, 10, 9, 0));
        sesionTrabajoService.registrarSesion(tareaId, usuarioId,
                fechaHora(2026, 12, 10, 9, 0), fechaHora(2026, 12, 10, 9, 30),
                TipoSesion.POMODORO, 30);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador")
                        .param("fecha", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Desglose por tarea"),
                        containsString("Progreso"),
                        containsString("Lavar coche"),
                        containsString("60 min"),
                        containsString("30 min")
                )));
    }

    @Test
    public void formularioNuevaTareaPermiteDuracionLibreEnMinutos() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("id=\"duracionMinutos\""),
                        containsString("type=\"number\"")
                )));
    }

    @Test
    public void planificadorAvisaDeRetrasoDeTareasVencidas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.modificaTarea(tareaId, "Lavar coche", null, null, null, null, false, 30, true);
        tareaService.planificarTarea(tareaId, fechaHora(LocalDate.now(), 0, 1));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/planificador"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Vas"),
                        containsString("minutos tarde"),
                        containsString("Reajustar las tareas siguientes")
                )));
    }
}
