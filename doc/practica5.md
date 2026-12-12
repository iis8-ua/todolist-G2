# Documentación Práctica 5

## Cambios técnicos introducidos

Esta práctica amplía la aplicación ToDoList con nuevas funcionalidades de organización, colaboración y planificación añadidas desde la versión 1.3.0. Los cambios abarcan la gestión de tareas, el trabajo en equipo, la planificación diaria y mejoras en la cuenta de usuario.

### Gestión y organización de tareas

La entidad `Tarea` incorpora nuevos campos para ampliar su ciclo de vida: `estado` (`Estado`: `TODO`, `IN_PROGRESS`, `DONE`), `color` (`ColorTarea`), `archivada`, `fechaLimite`, `fechaCreacion`, `fechaUltimaModificacion`, `duracionMinutos`, `destacada` y `fechaPlanificada`. La tarea también puede quedar asociada a una categoría y a un proyecto.

Se añadieron categorías personalizadas por usuario (`Categoria`, `CategoriaData`, `CategoriaRepository`, `CategoriaService` y `CategoriaController`) para clasificar tareas con un nombre y un color. Las plantillas `listaCategorias.html`, `formEditarCategoria.html` y el selector de categoría en los formularios de tarea permiten crearlas, editarlas y asignarlas.

Las tareas pueden dividirse en pasos mediante subtareas (`Subtarea`, `SubtareaData`, `SubtareaService` y `SubtareaController`). Cada subtarea tiene título y estado de completado, y la vista de detalle muestra el progreso asociado.

Se incorporó el archivado de tareas y la vista `tareasArchivadas.html`, además del historial de cambios (`Historial`, `TipoHistorial`, `HistorialData`) para registrar eventos relevantes de la tarea. También se añadió soporte de comentarios (`Comentario`, `ComentarioData`, `ComentarioService` y `ComentarioController`) en la vista de detalle de la tarea.

### Proyectos

Se añadió la entidad `Proyecto` para agrupar tareas. El modelo incluye la relación con tareas y con los usuarios participantes, y la capa de servicio/controlador permite gestionar los proyectos y asociar tareas a ellos desde la lógica de la aplicación.

### Planificador y reajuste de pendientes

Se incorporó un planificador diario (`planificador.html`) que muestra las tareas planificadas de un día y un resumen de la planificación. `TareaService` ofrece consultas de tareas planificadas por día y `PlanificadorController` prepara la vista con la fecha seleccionada, el horario del usuario y el resumen calculado.

El reajuste del planificador se implementa con `ReajustePlanificadorController`, `ReajustePlanificadorService` y la plantilla `reajustePlanificador.html`. El servicio calcula propuestas (`PropuestaReajuste`) para mover tareas pendientes no archivadas dentro de la jornada del usuario, respetando la hora de inicio y fin configuradas, la duración de la tarea (30 minutos por defecto) y un margen de 5 minutos entre bloques.

Para días con retraso, `calcularReajuste()` desplaza las tareas desde un inicio posible calculado a partir de la hora actual y marca como no encajables las que no caben antes del fin de jornada. Para días pasados, `reprogramarPendientes()` busca huecos libres en días siguientes, evitando solapamientos con tareas ya planificadas y limitando la búsqueda a 30 días. Si una tarea no cabe en la jornada o no se encuentra hueco, la propuesta se marca como no reprogramable.

La aplicación del reajuste puede hacerse de forma manual mediante `ReajusteForm` y `PropuestaReajusteForm`: el usuario puede revisar cada propuesta, decidir si se mueve y ajustar la nueva fecha. El servicio valida las fechas indicadas y devuelve errores por tarea cuando la propuesta no es válida.

### Sesiones de trabajo y Pomodoro

Se añadió el registro de sesiones de trabajo (`SesionTrabajo`, `SesionTrabajoData`, `SesionTrabajoService` y `SesionTrabajoController`) para guardar el inicio, fin, duración y tipo de sesión asociada a una tarea y usuario. La vista `concentracion.html` permite trabajar en modo concentración sobre una tarea.

La configuración personal de Pomodoro se gestiona con `ConfiguracionPomodoro`, `ConfiguracionPomodoroData`, `ConfiguracionPomodoroService` y `ConfiguracionPomodoroController`. El usuario puede ajustar minutos de trabajo, descanso corto, descanso largo y número de pomodoros hasta el descanso largo desde `formConfiguracionPomodoro.html`.

### Cuenta, verificación y acceso

La cuenta de usuario incorpora imagen de perfil y horario de jornada (`horaInicioJornada` y `horaFinJornada`), configurable desde la edición de perfil y desde `formHorario.html`. Estos datos se usan tanto en la cuenta como en el planificador.

Se añadió la verificación de cuenta mediante `VerificacionCuenta` y `VerificacionCuentaService`, con soporte para reenviar la confirmación desde `formReenviarConfirmacion.html`. También se incorporó el inicio de sesión social con Google y GitHub mediante `OAuthController`, `OAuthService` y la entidad `CuentaExterna`, que vincula el proveedor externo con el usuario de la aplicación.

### Roles y permisos en equipos

Los equipos pasan de una relación simple de pertenencia a una membresía con rol. Se añadió el enumerado `RolEquipo` (`ADMIN`, `MIEMBRO`) y la entidad `EquipoUsuario`, que representa la relación equipo-usuario con su rol. La entidad `Equipo` incorpora el creador y la colección de membresías.

Al crear un equipo, `EquipoService.crearEquipo()` puede recibir el identificador del creador: si existe, se guarda como creador y se añade como administrador del equipo. Los nuevos miembros se incorporan como `MIEMBRO` por defecto.

La gestión del equipo queda protegida por `puedeGestionarEquipo()`, que autoriza al administrador global, al creador del equipo o a un miembro con rol `ADMIN`. `EquipoService` permite cambiar roles, expulsar miembros y controlar casos límite: el creador no puede dejar de ser administrador, no se puede expulsar al creador y el equipo debe conservar al menos un administrador.

`EquipoController` añade la acción para cambiar el rol de un miembro y usa las comprobaciones de permisos en las operaciones de edición, eliminación y expulsión. La vista `listaEquipos.html` y `descripcionEquipo.html` muestran la información de gestión según los permisos del usuario.

## Cambios en el esquema de Base de Datos

### Versión 1.3.0 - 1.4.0

El esquema de la versión 1.4.0 se define en `sql/schema-1.3.0-1.4.0.sql` como migración sobre la versión 1.3.0. Mantiene las tablas existentes e incorpora nuevas columnas y tablas para tareas, planificación, colaboración y autenticación.

Cambios principales en tablas existentes:

| Tabla | Cambio |
|-------|--------|
| `usuarios` | Se añaden `imagen`, `confirmado`, `hora_inicio_jornada` y `hora_fin_jornada`. |
| `equipos` | Se añaden `imagen` y `creador_id` (clave foránea a `usuarios`). |
| `tareas` | Se añaden `estado`, `color`, `archivada`, `fecha_limite`, `fecha_creacion`, `fecha_ultima_modificacion`, `asignada_por_id`, `duracion_minutos`, `destacada`, `fecha_planificada`, `categoria_id` y `proyecto_id`. |
| `equipo_usuario` | Pasa a ser una entidad de membresía con `id` propio, clave única `(fk_equipo, fk_usuario)` y columna `rol` (`ADMIN` o `MIEMBRO`, por defecto `MIEMBRO`). |

Nuevas tablas:

| Tabla | Campos principales | Relaciones |
|-------|--------------------|------------|
| `categorias` | `id`, `nombre`, `color`, `usuario_id` | `usuario_id` referencia a `usuarios.id`. |
| `subtareas` | `id`, `titulo`, `tarea_id`, `completada` | `tarea_id` referencia a `tareas.id`. |
| `comentarios` | `id`, `texto`, `fecha_creacion`, `tarea_id`, `usuario_id` | Referencias a `tareas.id` y `usuarios.id`. |
| `historial` | `id`, `tipo`, `descripcion`, `fecha`, `tarea_id` | `tarea_id` referencia a `tareas.id`. |
| `proyectos` | `id`, `nombre` | Agrupa tareas mediante `tareas.proyecto_id`. |
| `sesiones_trabajo` | `id`, `tarea_id`, `usuario_id`, `inicio`, `fin`, `duracion_minutos`, `tipo` | Referencias a `tareas.id` y `usuarios.id`. |
| `configuraciones_pomodoro` | `id`, `usuario_id`, `minutos_trabajo`, `minutos_descanso`, `minutos_descanso_largo`, `pomodoros_hasta_descanso_largo` | `usuario_id` referencia a `usuarios.id`. |
| `verificaciones_cuenta` | `id`, `token`, `usuario_id`, `fecha_expiracion`, `usado` | `usuario_id` referencia a `usuarios.id`. |
| `cuentas_externas` | `id`, `usuario_id`, `provider`, `provider_user_id`, `email` | `usuario_id` referencia a `usuarios.id`; única por proveedor/usuario externo. |

La migración también inicializa los roles de equipo existentes: los usuarios creadores de un equipo pasan a tener rol `ADMIN` en `equipo_usuario`.

## Pair programming

Se realizaron dos sesiones de *pair programming* siguiendo el método conductor/navegador (*driver/navigator*): en cada sesión, una persona se encargaba de programar mientras la otra supervisaba, revisaba el código y proponía mejoras o correcciones. En general, las impresiones del equipo concluyen en que el *pair programming* resulta realmente útil para comprender código ajeno que después deberá ser modificado, por lo que se evitan problemas de no comprender el código en su totalidad a medida que este crece. Sin embargo, también es cierto que ralentiza ligeramente los tiempos de desarrollo, pues al menos con el método conductor/navegador, el número de personas escribiendo código se redujo a la mitad.

## Avance del desarrollo

### Contratiempo durante el desarrollo

Durante la práctica, ImLecus (Marcos González) perdió sus claves de autenticación en dos pasos (2FA) y no pudo seguir trabajando desde su cuenta habitual. Para continuar con el desarrollo, pasó a usar la cuenta mgf-dev (también Marcos González). Por este motivo, el repositorio muestra 5 colaboradores en total, aunque corresponden a 4 integrantes del equipo.

### 6 de diciembre de 2026

![Captura 1 - 2026-12-06](capturas/Captura%20desde%202026-12-06%2017-40-11.png)
![Captura 2 - 2026-12-06](capturas/Captura%20desde%202026-12-06%2017-57-07.png)

### 7 de diciembre de 2026

![Captura 1 - 2026-12-07](capturas/Captura%20desde%202026-12-07%2018-21-27.png)
![Captura 2 - 2026-12-07](capturas/Captura%20desde%202026-12-07%2018-21-45.png)

### 8 de diciembre de 2026

![Captura 1 - 2026-12-08](capturas/Captura%20desde%202026-12-08%2014-27-13.png)
![Captura 2 - 2026-12-08](capturas/Captura%20desde%202026-12-08%2014-27-22.png)

### 12 de diciembre de 2026

![Captura 1 - 2026-12-12](capturas/Captura%20desde%202026-12-12%2011-17-07.png)
![Captura 2 - 2026-12-12](capturas/Captura%20desde%202026-12-12%2011-17-20.png)
