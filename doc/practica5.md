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

Se incorporó un planificador diario (`planificador.html`) que muestra las tareas planificadas de un día y un resumen de la planificación. `TareaService` ofrece consultas de tareas planificadas por día y `TareaController` prepara la vista con la fecha seleccionada, el horario del usuario y el resumen calculado.

El reajuste del planificador se implementa con `ReajustePlanificadorController`, `ReajustePlanificadorService` y la plantilla `reajustePlanificador.html`. El servicio calcula propuestas (`PropuestaReajuste`) para mover tareas pendientes no archivadas dentro de la jornada del usuario, respetando la hora de inicio y fin configuradas, la duración de la tarea (30 minutos por defecto) y un margen de 5 minutos entre bloques.

Para días con retraso, `calcularReajuste()` desplaza las tareas desde un inicio posible calculado a partir de la hora actual y marca como no encajables las que no caben antes del fin de jornada. Para días pasados, `reprogramarPendientes()` busca huecos libres en días siguientes, evitando solapamientos con tareas ya planificadas y limitando la búsqueda a 30 días. Si una tarea no cabe en la jornada o no se encuentra hueco, la propuesta se marca como no reprogramable.

La aplicación del reajuste puede hacerse de forma manual mediante `ReajusteForm` y `PropuestaReajusteForm`: el usuario puede revisar cada propuesta, decidir si se mueve y ajustar la nueva fecha. El servicio valida las fechas indicadas y devuelve errores por tarea cuando la propuesta no es válida.

### Sesiones de trabajo y Pomodoro

Se añadió el registro de sesiones de trabajo (`SesionTrabajo`, `SesionTrabajoData`, `SesionTrabajoService` y `SesionTrabajoController`) para guardar el inicio, fin, duración y tipo de sesión asociada a una tarea y usuario. La vista `concentracion.html` permite trabajar en modo concentración sobre una tarea.

La configuración personal de Pomodoro se gestiona con `ConfiguracionPomodoro`, `ConfiguracionPomodoroData`, `ConfiguracionPomodoroService` y `ConfiguracionPomodoroController`. El usuario puede ajustar minutos de trabajo, descanso corto, descanso largo y número de pomodoros hasta el descanso largo desde `formConfiguracionPomodoro.html`.

### Cuenta, verificación y acceso

La cuenta de usuario incorpora imagen de perfil y horario de jornada (`horaInicioJornada` y `horaFinJornada`), configurable desde `/cuenta/horario` y `formHorario.html`. Estos datos se usan tanto en la cuenta como en el planificador.

Se añadió la verificación de cuenta mediante `VerificacionCuenta` y `VerificacionCuentaService`, con soporte para reenviar la confirmación desde `formReenviarConfirmacion.html`. También se incorporó el inicio de sesión social con Google y GitHub mediante `OAuthController`, `OAuthService` y la entidad `CuentaExterna`, que vincula el proveedor externo con el usuario de la aplicación.

### Roles y permisos en equipos

Los equipos pasan de una relación simple de pertenencia a una membresía con rol. Se añadió el enumerado `RolEquipo` (`ADMIN`, `MIEMBRO`) y la entidad `EquipoUsuario`, que representa la relación equipo-usuario con su rol. La entidad `Equipo` incorpora el creador y la colección de membresías.

Al crear un equipo, `EquipoService.crearEquipo()` puede recibir el identificador del creador: si existe, se guarda como creador y se añade como administrador del equipo. Los nuevos miembros se incorporan como `MIEMBRO` por defecto.

La gestión del equipo queda protegida por `puedeGestionarEquipo()`, que autoriza al administrador global, al creador del equipo o a un miembro con rol `ADMIN`. `EquipoService` permite cambiar roles, expulsar miembros y controlar casos límite: el creador no puede dejar de ser administrador, no se puede expulsar al creador y el equipo debe conservar al menos un administrador.

`EquipoController` añade la acción para cambiar el rol de un miembro y usa las comprobaciones de permisos en las operaciones de edición, eliminación y expulsión. La vista `listaEquipos.html` y `descripcionEquipo.html` muestran la información de gestión según los permisos del usuario.

## Tareas de equipo

Se añadió la posibilidad de crear tareas cuyo propietario es un equipo y asignarlas a uno de sus miembros.

### Modelo

- `Tarea` incorpora la relación `equipo`.
- `usuario` puede quedar a `null` cuando una tarea de equipo no tiene responsable.
- La migración añade `tareas.equipo_id`.
- La clave foránea `tareas_equipo_fkey` referencia `equipos.id` con `ON DELETE SET NULL`.

### Funcionalidad

- Crear tareas desde el detalle del equipo.
- Asignar la tarea a un miembro del equipo.
- Mostrar las tareas de equipo solo a sus miembros.
- Liberar la tarea cuando el responsable sale o es expulsado del equipo.
- Eliminar las tareas del equipo cuando se elimina el equipo.

### Permisos

- Solo los miembros pueden ver las tareas de su equipo.
- La asignación y gestión siguen las reglas de permisos del equipo.
- El creador y los administradores del equipo pueden gestionar sus tareas.

### Tests

- `TareaServiceTest`: creación y asignación de tareas de equipo.
- `EquipoWebTest`: visibilidad y gestión desde la interfaz.
- `TareaTest`: modelo y relación con equipo.
- `TareaWebTest`: integración con el listado y el detalle.

## Cambios en el esquema de Base de Datos

### Versión 1.3.0 - 1.4.0

El esquema de la versión 1.4.0 se define en `sql/schema-1.3.0-1.4.0.sql` como migración sobre la versión 1.3.0. Mantiene las tablas existentes e incorpora nuevas columnas y tablas para tareas, planificación, colaboración y autenticación.

Cambios principales en tablas existentes:

| Tabla | Cambio |
|-------|--------|
| `usuarios` | Se añaden `imagen`, `confirmado`, `hora_inicio_jornada` y `hora_fin_jornada`. |
| `equipos` | Se añaden `imagen` y `creador_id` (clave foránea a `usuarios`). |
| `tareas` | Se añaden `estado`, `color`, `archivada`, `fecha_limite`, `fecha_creacion`, `fecha_ultima_modificacion`, `asignada_por_id`, `duracion_minutos`, `destacada`, `fecha_planificada`, `categoria_id`, `proyecto_id` y `equipo_id`; `usuario_id` pasa a ser opcional para las tareas de equipo. |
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

Se realizaron dos sesiones de *pair programming* siguiendo el método conductor/navegador (*driver/navigator*). En cada sesión se organizaron dos parejas simultáneas y se completaron cuatro turnos de 20 minutos en total, con cambio de rol entre conductor y navegante.

### Sesión 1 — 2 de diciembre de 2026, 11:00–13:00

Participantes: Israel, Marcos, Youssef y Danil.

| Turno | Pareja | Conductor/a | Navegante | Trabajo realizado |
|---|---|---|---|---|
| 1 | Israel / Marcos | Israel | Marcos | Modelo y servicio del estado de las tareas: `TODO`, `IN_PROGRESS` y `DONE`. |
| 2 | Israel / Marcos | Marcos | Israel | Tests de cambio de estado y revisión de los controladores afectados. |
| 3 | Youssef / Danil | Youssef | Danil | Adaptación del listado y de las tarjetas de tarea para mostrar el estado. |
| 4 | Youssef / Danil | Danil | Youssef | Pruebas de integración, estilos de los badges y revisión del PR. |

**Resultado:** la funcionalidad de estado de las tareas quedó integrada con sus pruebas y su representación visual.

**Conclusión:** el pair programming ayudó a detectar casos límite en las transiciones de estado y a unificar el criterio entre modelo, servicio y plantillas. También sirvió para que los miembros menos familiarizados con esa parte del código comprendieran mejor el flujo completo.

### Sesión 2 — 9 de diciembre de 2026, 11:00–13:00

Participantes: Israel, Marcos, Youssef y Danil.

| Turno | Pareja | Conductor/a | Navegante | Trabajo realizado |
|---|---|---|---|---|
| 1 | Israel / Youssef | Israel | Youssef | Consulta de tareas planificadas por día y cálculo del resumen del planificador. |
| 2 | Israel / Youssef | Youssef | Israel | Pruebas de duración, rango planificado y visualización de la jornada. |
| 3 | Marcos / Danil | Marcos | Danil | Servicio y repositorio de sesiones de trabajo para el tiempo real. |
| 4 | Marcos / Danil | Danil | Marcos | Integración del tiempo real en el planificador y pruebas de regresión. |

**Resultado:** se consolidaron el planificador diario y el cálculo del tiempo real por tarea y por día.

**Conclusión:** la sesión permitió repartir el trabajo entre dos parejas y revisar la integración de dos funcionalidades relacionadas. El cambio de conductor ayudó a detectar dependencias entre el planificador y las sesiones de trabajo que no eran evidentes en una lectura individual.

## Retrospectiva del sprint

- **Fecha:** 12 de diciembre de 2026
- **Duración:** 18:00–19:00
- **Participantes:** Israel, Marcos, Youssef y Danil

### Qué funcionó bien

- El pair programming permitió compartir contexto sobre partes del código que no conocían todos los miembros.
- Las ramas por issue y los pull requests facilitaron la revisión y evitaron integraciones grandes y difíciles.
- Los tests automáticos detectaron regresiones al integrar funcionalidades relacionadas.
- La división por funcionalidades permitió avanzar en paralelo en tareas, equipos, planificador, Pomodoro y cuenta.
- La revisión cruzada de PRs mejoró la calidad del código y redujo errores en las plantillas.

### Qué funcionó regular

- La documentación y la preparación de la release se dejaron demasiado para el final.
- Algunas ramas estuvieron abiertas mucho tiempo y acumularon conflictos con `develop`.
- Las pruebas manuales con PostgreSQL se concentraron al final, en lugar de hacerse al cerrar cada historia.
- La incidencia con el segundo factor de autenticación de una cuenta obligó a cambiar de usuario y generó confusión en el historial de colaboradores.
- La estimación inicial de algunas tareas fue optimista, especialmente en las que tocaban varias capas.

### Acciones de mejora

- Cerrar la release y la documentación con más margen antes de la entrega.
- Integrar `develop` en las ramas de trabajo con más frecuencia.
- Probar cada historia en PostgreSQL antes de moverla a terminada.
- Mantener actualizado el documento de la práctica mientras se desarrolla cada funcionalidad.
- Reservar una sesión final solo para despliegue, copias de seguridad y verificación en producción.

## Release 1.4.0 y puesta en producción

- **Fecha de release:** 13 de diciembre de 2026
- **Versión:** 1.4.0
- **Tag:** `v1.4.0`
- **GitHub Release:** `https://github.com/iis8-ua/todolist-G2/releases/tag/v1.4.0`
- **Imagen Docker:** `israelizqdo9/mads-todolist-equipo02:1.4.0`
- **URL de producción:** `http://localhost:8080`

### Artefactos SQL

| Archivo | Contenido |
|---|---|
| `sql/backup-18112026.sql` | Copia de seguridad anterior a la actualización a 1.4.0. |
| `sql/schema-1.3.0-1.4.0.sql` | Script de migración de 1.3.0 a 1.4.0. |
| `sql/schema-1.4.0.sql` | Esquema completo de la versión 1.4.0, sin datos. |
| `sql/backup-13122026.sql` | Copia de seguridad posterior a la migración y a las pruebas en producción. |

### Proceso de publicación

1. Generar la copia de seguridad previa de producción.
2. Aplicar el script `schema-1.3.0-1.4.0.sql` sobre la base de datos de producción.
3. Comprobar que las tablas y columnas nuevas existen.
4. Actualizar `pom.xml` a la versión 1.4.0.
5. Crear la rama `release-1.4.0` e integrarla en `main`.
6. Crear el tag `v1.4.0`.
7. Publicar el GitHub Release.
8. Construir y subir la imagen Docker 1.4.0.
9. Desplegar el contenedor con el perfil `postgres-prod`.
10. Probar las funcionalidades nuevas en producción.
11. Añadir datos de prueba.
12. Generar la copia de seguridad posterior.

> La release se considerará cerrada cuando todas las comprobaciones estén marcadas.

### Comprobaciones en producción

- [x] Registro e inicio de sesión.
- [x] Confirmación de cuenta.
- [x] Edición de perfil y horario.
- [x] Gestión de tareas, categorías y subtareas.
- [x] Tareas de equipo y asignación de responsables.
- [x] Planificador diario.
- [x] Capacidad y estado del plan.
- [x] Reajuste de hoy y de días futuros.
- [x] Reprogramación de días pasados.
- [x] Edición manual del reajuste.
- [x] Modo concentración.
- [x] Temporizador y ciclos Pomodoro.
- [x] Sesiones de trabajo e historial.
- [x] Copia de seguridad posterior generada.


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
