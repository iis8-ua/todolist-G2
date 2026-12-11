package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.RolEquipo;
import madstodolist.service.EquipoService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class EquipoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Map<String, Long> addUsuarioEquipoBD() {
        return addUsuarioEquipoBD(false);
    }

    private Map<String, Long> addAdminEquipoBD() {
        return addUsuarioEquipoBD(true);
    }

    private Map<String, Long> addUsuarioEquipoBD(boolean administrador) {
        UsuarioData usuarioLogueado = new UsuarioData();
        usuarioLogueado.setEmail("admin@ua");
        usuarioLogueado.setPassword("123");
        usuarioLogueado.setAdministrador(administrador);
        usuarioLogueado = usuarioService.registrar(usuarioLogueado);

        UsuarioData miembro1 = new UsuarioData();
        miembro1.setEmail("miembro1@ua");
        miembro1.setPassword("123");
        miembro1.setNombre("Miembro Uno");
        miembro1 = usuarioService.registrar(miembro1);

        UsuarioData miembro2 = new UsuarioData();
        miembro2.setEmail("miembro2@ua");
        miembro2.setPassword("123");
        miembro2.setNombre("Miembro Dos");
        miembro2 = usuarioService.registrar(miembro2);

        EquipoData equipo = equipoService.crearEquipo("Proyecto P1");
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro1.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro2.getId());

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioLogueado.getId());
        ids.put("equipoId", equipo.getId());
        ids.put("miembro1Id", miembro1.getId());
        return ids;
    }

    @Test
    public void listaEquipos() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(view().name("listaEquipos"))
                .andExpect(content().string(containsString("Proyecto P1")))
                .andExpect(content().string(containsString("Ver miembros")));
    }

    @Test
    public void descripcionEquipo() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(view().name("descripcionEquipo"))
                .andExpect(content().string(containsString("Proyecto P1")))
                .andExpect(content().string(containsString("miembro1@ua")))
                .andExpect(content().string(containsString("miembro2@ua")))
                .andExpect(content().string(containsString("Unirme al equipo")));
    }

    @Test
    public void formularioNuevoEquipo() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(get("/equipos/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevoEquipo"))
                .andExpect(content().string(containsString("Nuevo equipo")));
    }

    @Test
    public void crearEquipoWeb() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(post("/equipos/nueva")
                        .param("nombre", "Proyecto P2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("mensaje", "Equipo creado correctamente"));

        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Proyecto P2")));
    }

    @Test
    public void unirseEquipo() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/unirse"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("mensaje", "Te has unido al equipo correctamente"));

        // El equipo ya aparece como equipo del usuario y se ofrece salir de él
        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Salir del equipo")));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Salir del equipo")));
    }

    @Test
    public void salirEquipo() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();
        equipoService.añadirUsuarioAEquipo(ids.get("equipoId"), ids.get("usuarioId"));

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/salir"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("mensaje", "Has dejado el equipo correctamente"));

        // El equipo ya no aparece como equipo del usuario y se ofrece unirse de nuevo
        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Unirme al equipo")));
    }

    @Test
    public void ultimoAdministradorNoPuedeSalirYSeMantieneEnDetalle() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("creadorId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/salir"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("error", "El último administrador no puede salir"));
    }

    @Test
    public void crearEquipoSinNombre() throws Exception {
        // GIVEN
        Map<String, Long> ids = addUsuarioEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(post("/equipos/nueva")
                        .param("nombre", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("formNuevoEquipo"))
                .andExpect(content().string(containsString("El equipo no tiene nombre")));
    }

    @Test
    public void renombrarEquipoWeb() throws Exception {
        // GIVEN
        Map<String, Long> ids = addAdminEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/editar")
                        .param("nombre", "Proyecto P2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("mensaje", "Equipo renombrado correctamente"));

        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Proyecto P2")))
                .andExpect(content().string(not(containsString("Proyecto P1"))));
    }

    @Test
    public void eliminarEquipoWeb() throws Exception {
        // GIVEN
        Map<String, Long> ids = addAdminEquipoBD();

        // WHEN
        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("usuarioId"));

        // THEN
        this.mockMvc.perform(delete("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk());

        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Proyecto P1"))));

        assertThat(equipoService.equiposUsuario(ids.get("miembro1Id"))).isEmpty();
    }

    private Map<String, Long> addEquipoConCreadorBD() {
        UsuarioData creador = new UsuarioData();
        creador.setEmail("creador@ua");
        creador.setPassword("123");
        creador.setNombre("Creador");
        creador.setAdministrador(false);
        creador = usuarioService.registrar(creador);

        UsuarioData miembro = new UsuarioData();
        miembro.setEmail("miembro@ua");
        miembro.setPassword("123");
        miembro.setNombre("Miembro");
        miembro = usuarioService.registrar(miembro);

        EquipoData equipo = equipoService.crearEquipo("Proyecto Creador", creador.getId());
        equipoService.añadirUsuarioAEquipo(equipo.getId(), miembro.getId());

        Map<String, Long> ids = new HashMap<>();
        ids.put("creadorId", creador.getId());
        ids.put("miembroId", miembro.getId());
        ids.put("equipoId", equipo.getId());
        return ids;
    }

    @Test
    public void creadorPuedeRenombrarEquipo() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("creadorId")); //usuario logueado es el creador

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/editar")
                        .param("nombre", "Proyecto Renombrado"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos"))
                .andExpect(flash().attribute("mensaje", "Equipo renombrado correctamente")); //comprueba el mesnaje flash de exito

        this.mockMvc.perform(get("/equipos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Proyecto Renombrado")));
    }

    @Test
    public void miembroNoPuedeRenombrarEquipo() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId")); //usuario logueado es un miembro normal

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId") + "/editar")
                        .param("nombre", "Proyecto Renombrado"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void creadorPuedeExpulsarMiembro() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("creadorId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId")
                        + "/miembros/" + ids.get("miembroId") + "/expulsar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")))
                .andExpect(flash().attribute("mensaje", "Miembro expulsado correctamente"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("miembro@ua"))));
    }

    @Test
    public void detalleMuestraRolAdministrador() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("creadorId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Administrador")))
                .andExpect(content().string(containsString("Miembro")));
    }

    @Test
    public void administradorPuedeCambiarRolDesdeWeb() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("creadorId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId")
                        + "/miembros/" + ids.get("miembroId") + "/rol")
                        .param("rol", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + ids.get("equipoId")));

        assertThat(equipoService.rolEnEquipo(ids.get("equipoId"), ids.get("miembroId")))
                .isEqualTo(RolEquipo.ADMIN);
    }

    @Test
    public void administradorDelEquipoVeGestionEnListado() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();
        equipoService.cambiarRolEquipo(
                ids.get("equipoId"), ids.get("miembroId"), RolEquipo.ADMIN, ids.get("creadorId"));

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        String html = this.mockMvc.perform(get("/equipos"))
                .andReturn().getResponse().getContentAsString();

        String mis = seccion(html, "mis-equipos");
        assertThat(mis).contains("Editar").contains("Eliminar");
    }

    @Test
    public void administradorNoVeAccionesSobreSiMismo() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();
        equipoService.cambiarRolEquipo(
                ids.get("equipoId"), ids.get("miembroId"), RolEquipo.ADMIN, ids.get("creadorId"));

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        this.mockMvc.perform(get("/equipos/" + ids.get("equipoId")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Expulsar"))))
                .andExpect(content().string(not(containsString("Hacer miembro"))))
                .andExpect(content().string(not(containsString("Hacer administrador"))));
    }

    @Test
    public void miembroNoPuedeCambiarRolWeb() throws Exception {
        Map<String, Long> ids = addEquipoConCreadorBD();

        when(managerUserSession.usuarioLogeado()).thenReturn(ids.get("miembroId"));

        this.mockMvc.perform(post("/equipos/" + ids.get("equipoId")
                        + "/miembros/" + ids.get("creadorId") + "/rol")
                        .param("rol", "ADMIN"))
                .andExpect(status().isForbidden());
    }

    private String seccion(String html, String id) {
        int inicio = html.indexOf("id=\"" + id + "\"");
        int fin = html.indexOf("</section>", inicio);
        return html.substring(inicio, fin);
    }

    @Test
    public void listaEquiposSeparaMisEquiposYDisponibles() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        EquipoData mio = equipoService.crearEquipo("Equipo Mío", usuario.getId());
        equipoService.crearEquipo("Equipo Otro");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        String html = this.mockMvc.perform(get("/equipos")).andReturn().getResponse().getContentAsString();

        String mis = seccion(html, "mis-equipos");
        String disponibles = seccion(html, "equipos-disponibles");

        assertThat(mis).contains("Equipo Mío").doesNotContain("Equipo Otro");
        assertThat(disponibles).contains("Equipo Otro").doesNotContain("Equipo Mío");
        assertThat(html.indexOf("Mis equipos")).isLessThan(html.indexOf("Equipos disponibles"));
    }
    @Test
    public void listaEquiposMuestraElNombreUnaSolaVez() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        equipoService.crearEquipo("Equipo Único", usuario.getId());

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        String html = this.mockMvc.perform(get("/equipos")).andReturn().getResponse().getContentAsString();

        assertThat(html.split("Equipo Único", -1).length - 1).isEqualTo(1);
    }
    @Test
    public void listaEquiposMuestraBotonesSegunParticipacion() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        equipoService.crearEquipo("Equipo Mío", usuario.getId());
        equipoService.crearEquipo("Equipo Otro");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        String html = this.mockMvc.perform(get("/equipos")).andReturn().getResponse().getContentAsString();

        String mis = seccion(html, "mis-equipos");
        String disponibles = seccion(html, "equipos-disponibles");

        assertThat(mis).contains("Salir del equipo").doesNotContain("Unirme");
        assertThat(disponibles).contains("Unirme").doesNotContain("Salir del equipo");
    }
}
