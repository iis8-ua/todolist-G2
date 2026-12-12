package madstodolist.repository;


import madstodolist.model.ColorTarea;
import madstodolist.model.Estado;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.Calendar;
import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    EntityManager entityManager;

    //
    // Tests modelo Tarea en memoria, sin la conexión con la BD
    //

    @Test
    public void crearTarea() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una nueva tarea con ese usuario,

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // THEN
        // el título y el usuario de la tarea son los correctos.

        assertThat(tarea.getTitulo()).isEqualTo("Práctica 1 de MADS");
        assertThat(tarea.getUsuario()).isEqualTo(usuario);
    }

    @Test
    public void tareaNuevaSeCreaConEstadoTodo() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.getEstado()).isEqualTo(Estado.TODO);
    }

    @Test
    public void tareaNuevaNoTieneColor() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.getColor()).isNull();
    }

    @Test
    public void tareaNuevaNoEstaArchivada() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.isArchivada()).isFalse();
    }

    @Test
    public void laListaDeTareasDeUnUsuarioSeActualizaEnMemoriaConUnaNuevaTarea() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una tarea de ese usuario,

        Set<Tarea> tareas = usuario.getTareas();
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // THEN
        // la tarea creada se ha añadido a la lista de tareas del usuario.

        assertThat(usuario.getTareas()).contains(tarea);
        assertThat(tareas).contains(tarea);
    }

    @Test
    public void comprobarIgualdadTareasSinId() {
        // GIVEN
        // Creadas tres tareas sin identificador, y dos de ellas con
        // la misma descripción

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea3 = new Tarea(usuario, "Pagar el alquiler");

        // THEN
        // son iguales (Equal) las tareas que tienen la misma descripción.

        assertThat(tarea1).isEqualTo(tarea2);
        assertThat(tarea1).isNotEqualTo(tarea3);
    }

    @Test
    public void comprobarIgualdadTareasConId() {
        // GIVEN
        // Creadas tres tareas con distintas descripciones y dos de ellas
        // con el mismo identificador,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Lavar la ropa");
        Tarea tarea3 = new Tarea(usuario, "Pagar el alquiler");
        tarea1.setId(1L);
        tarea2.setId(2L);
        tarea3.setId(1L);

        // THEN
        // son iguales (Equal) las tareas que tienen el mismo identificador.

        assertThat(tarea1).isEqualTo(tarea3);
        assertThat(tarea1).isNotEqualTo(tarea2);
    }

    //
    // Tests TareaRepository.
    // El código que trabaja con repositorios debe
    // estar en un entorno transactional, para que todas las peticiones
    // estén en la misma conexión a la base de datos, las entidades estén
    // conectadas y sea posible acceder a colecciones LAZY.
    //

    @Test
    @Transactional
    public void guardarTareaEnBaseDatos() {
        // GIVEN
        // Un usuario en la base de datos.

        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // WHEN
        // salvamos la tarea en la BD,

        tareaRepository.save(tarea);

        // THEN
        // se actualiza el id de la tarea,

        assertThat(tarea.getId()).isNotNull();

        // y con ese identificador se recupera de la base de datos la tarea
        // con los valores correctos de las propiedades y la relación con
        // el usuario actualizado también correctamente (la relación entre tarea
        // y usuario es EAGER).

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getTitulo()).isEqualTo(tarea.getTitulo());
        assertThat(tareaBD.getUsuario()).isEqualTo(usuario);
    }

    @Test
    @Transactional
    public void salvarTareaEnBaseDatosConUsuarioNoBDLanzaExcepcion() {
        // GIVEN
        // Un usuario nuevo que no está en la BD
        // y una tarea asociada a ese usuario,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // WHEN // THEN
        // se lanza una excepción al intentar persistir la tarea en la BD

        Assertions.assertThrows(Exception.class, () -> {
            tareaRepository.save(tarea);
            entityManager.flush();
        });
    }

    @Test
    @Transactional
    public void unUsuarioTieneUnaListaDeTareas() {
        // GIVEN
        // Un usuario con 2 tareas en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Long usuarioId = usuario.getId();

        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Renovar el DNI");
        tareaRepository.save(tarea1);
        tareaRepository.save(tarea2);

        // WHEN
        // recuperamos el ususario de la base de datos,

        Usuario usuarioRecuperado = usuarioRepository.findById(usuarioId).orElse(null);

        // THEN
        // su lista de tareas también se recupera, porque se ha
        // definido la relación de usuario y tareas como EAGER.

        assertThat(usuarioRecuperado.getTareas()).hasSize(2);
    }

    @Test
    @Transactional
    public void añadirUnaTareaAUnUsuarioEnBD() {
        // GIVEN
        // Un usuario en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Long usuarioId = usuario.getId();

        // WHEN
        // Creamos una nueva tarea con el usuario recuperado de la BD
        // y la salvamos,

        Usuario usuarioBD = usuarioRepository.findById(usuarioId).orElse(null);
        Tarea tarea = new Tarea(usuarioBD, "Práctica 1 de MADS");
        tareaRepository.save(tarea);
        Long tareaId = tarea.getId();

        // THEN
        // la tarea queda guardada en la BD asociada al usuario

        Tarea tareaBD = tareaRepository.findById(tareaId).orElse(null);
        assertThat(tareaBD).isEqualTo(tarea);
        assertThat(tarea.getUsuario()).isEqualTo(usuarioBD);

        // y si recuperamos el usuario se obtiene la nueva tarea
        usuarioBD = usuarioRepository.findById(usuarioId).orElse(null);
        assertThat(usuarioBD.getTareas()).contains(tareaBD);
    }


    @Test
    @Transactional
    public void cambioEnLaEntidadEnTransactionalModificaLaBD() {
        // GIVEN
        // Un usuario y una tarea en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        // Recuperamos la tarea
        Long tareaId = tarea.getId();
        tarea = tareaRepository.findById(tareaId).orElse(null);

        // WHEN
        // modificamos la descripción de la tarea

        tarea.setTitulo("Esto es una prueba");

        // THEN
        // la descripción queda actualizada en la BD.

        Tarea tareaBD = tareaRepository.findById(tareaId).orElse(null);
        assertThat(tareaBD.getTitulo()).isEqualTo(tarea.getTitulo());
    }

    @Test
    @Transactional
    public void tareaSeGuardaEnBDConEstadoTodo() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        assertThat(tareaBD.getEstado()).isEqualTo(Estado.TODO);
    }

    @Test
    @Transactional
    public void cambiarEstadoDeTareaSePersisteEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        tarea.setEstado(Estado.IN_PROGRESS);
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getEstado()).isEqualTo(Estado.IN_PROGRESS);
    }

    @Test
    @Transactional
    public void tareaSeGuardaEnBDConColor() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setColor(ColorTarea.AZUL);
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        assertThat(tareaBD.getColor()).isEqualTo(ColorTarea.AZUL);
    }

    @Test
    @Transactional
    public void quitarColorDeTareaSePersisteEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setColor(ColorTarea.VERDE);
        tareaRepository.save(tarea);

        tarea.setColor(null);
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getColor()).isNull();
    }

    @Test
    @Transactional
    public void tareaSeGuardaArchivadaEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setArchivada(true);
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        assertThat(tareaBD.isArchivada()).isTrue();
    }

    @Test
    @Transactional
    public void desarchivarTareaSePersisteEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setArchivada(true);
        tareaRepository.save(tarea);

        tarea.setArchivada(false);
        tareaRepository.save(tarea);

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.isArchivada()).isFalse();
    }

    @Test
    @Transactional
    public void tareaGuardaFechaYHoraEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Calendar calendario = Calendar.getInstance();
        calendario.clear();
        calendario.set(2026, Calendar.DECEMBER, 15, 14, 30, 0);
        Date fechaHora = calendario.getTime();

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setFechaLimite(fechaHora);
        tareaRepository.save(tarea);
        entityManager.flush();
        entityManager.clear();

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        Calendar recuperado = Calendar.getInstance();
        recuperado.setTime(tareaBD.getFechaLimite());
        assertThat(recuperado.get(Calendar.YEAR)).isEqualTo(2026);
        assertThat(recuperado.get(Calendar.MONTH)).isEqualTo(Calendar.DECEMBER);
        assertThat(recuperado.get(Calendar.DAY_OF_MONTH)).isEqualTo(15);
        assertThat(recuperado.get(Calendar.HOUR_OF_DAY)).isEqualTo(14);
        assertThat(recuperado.get(Calendar.MINUTE)).isEqualTo(30);
    }

    @Test
    public void tareaNuevaTieneFechaCreacion() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.getFechaCreacion()).isNotNull();
    }

    @Test
    public void tareaNuevaTieneFechaUltimaModificacion() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.getFechaUltimaModificacion()).isNotNull();
        assertThat(tarea.getFechaUltimaModificacion()).isEqualTo(tarea.getFechaCreacion());
    }

    @Test
    @Transactional
    public void tareaGuardaFechasEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Calendar calendario = Calendar.getInstance();
        calendario.clear();
        calendario.set(2026, Calendar.DECEMBER, 15, 14, 30, 0);
        Date fecha = calendario.getTime();

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setFechaCreacion(fecha);
        tarea.setFechaUltimaModificacion(fecha);
        tareaRepository.save(tarea);
        entityManager.flush();
        entityManager.clear();

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        Calendar recuperado = Calendar.getInstance();
        recuperado.setTime(tareaBD.getFechaCreacion());
        assertThat(recuperado.get(Calendar.YEAR)).isEqualTo(2026);
        assertThat(recuperado.get(Calendar.MONTH)).isEqualTo(Calendar.DECEMBER);
        assertThat(recuperado.get(Calendar.DAY_OF_MONTH)).isEqualTo(15);
        assertThat(recuperado.get(Calendar.HOUR_OF_DAY)).isEqualTo(14);
        assertThat(recuperado.get(Calendar.MINUTE)).isEqualTo(30);
    }

    @Test
    public void tareaNuevaNoTieneDuracion() {
        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        assertThat(tarea.getDuracionMinutos()).isNull();
    }

    @Test
    @Transactional
    public void tareaGuardaDuracionEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setDuracionMinutos(90);
        tareaRepository.save(tarea);
        entityManager.flush();
        entityManager.clear();

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getDuracionMinutos()).isEqualTo(90);
    }

    @Test
    @Transactional
    public void quitarDuracionDeTareaSePersisteEnBD() {
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tarea.setDuracionMinutos(90);
        tareaRepository.save(tarea);

        tarea.setDuracionMinutos(null);
        tareaRepository.save(tarea);
        entityManager.flush();
        entityManager.clear();

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getDuracionMinutos()).isNull();
    }
}
