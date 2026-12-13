package madstodolist.service;

import madstodolist.dto.PropuestaReajuste;
import madstodolist.dto.PropuestaReajusteForm;
import madstodolist.dto.ResumenRetraso;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Estado;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReajustePlanificadorService {

    private static final int BUFFER_MINUTOS = 5;
    private static final int DURACION_POR_DEFECTO = 30;
    private static final int MAX_DIAS_BUSQUEDA = 30;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private UsuarioService usuarioService;

    @Transactional(readOnly = true)
    public List<PropuestaReajuste> calcularReajuste(Long idUsuario, LocalDate dia,
            LocalDateTime ahora) {
        List<TareaData> pendientes = tareaService.tareasPlanificadasDia(idUsuario, dia).stream()
                .filter(tarea -> tarea.getEstado() != Estado.DONE)
                .filter(tarea -> !tarea.isArchivada())
                .sorted(Comparator.comparing(TareaData::getFechaPlanificada))
                .collect(Collectors.toList());

        List<PropuestaReajuste> propuestas = new ArrayList<>();
        if (pendientes.isEmpty()) {
            return propuestas;
        }

        UsuarioData usuario = usuarioService.findById(idUsuario);
        LocalTime horaInicio = usuario != null
                ? usuario.getHoraInicioJornada()
                : LocalTime.of(8, 0);
        LocalTime horaFin = usuario != null
                ? usuario.getHoraFinJornada()
                : LocalTime.of(22, 0);
        LocalDateTime inicioJornada = dia.atTime(horaInicio);
        LocalDateTime momento = ahora != null ? ahora : LocalDateTime.now();
        LocalDateTime primerInicio = toLocalDateTime(pendientes.get(0).getFechaPlanificada());
        LocalDateTime inicioPosible = momento.plusMinutes(BUFFER_MINUTOS);
        if (inicioPosible.isBefore(inicioJornada)) {
            inicioPosible = inicioJornada;
        }
        LocalDateTime cursor = inicioPosible.isAfter(primerInicio)
                ? inicioPosible
                : primerInicio;
        LocalDateTime finDia = dia.atTime(horaFin);

        for (TareaData tarea : pendientes) {
            int duracion = tarea.getDuracionMinutos() != null
                    ? tarea.getDuracionMinutos()
                    : DURACION_POR_DEFECTO;
            LocalDateTime original = toLocalDateTime(tarea.getFechaPlanificada());
            LocalDateTime inicio = original.isAfter(cursor) ? original : cursor;
            LocalDateTime finBloque = inicio.plusMinutes(duracion);
            Date fechaOriginal = new Date(tarea.getFechaPlanificada().getTime());

            if (finBloque.isAfter(finDia)) {
                LocalTime horaManana = original.toLocalTime();
                if (horaManana.isBefore(horaInicio)) {
                    horaManana = horaInicio;
                }
                LocalDateTime manana = dia.plusDays(1).atTime(horaManana);
                propuestas.add(new PropuestaReajuste(tarea, fechaOriginal, toDate(manana), true));
            } else {
                propuestas.add(new PropuestaReajuste(tarea, fechaOriginal, toDate(inicio), false));
                cursor = finBloque.plusMinutes(BUFFER_MINUTOS);
            }
        }

        return propuestas;
    }

    @Transactional(readOnly = true)
    public List<PropuestaReajuste> reprogramarPendientes(Long idUsuario, LocalDate diaOrigen,
            LocalDateTime ahora) {
        List<TareaData> pendientes = tareaService.tareasPlanificadasDia(idUsuario, diaOrigen).stream()
                .filter(tarea -> tarea.getEstado() != Estado.DONE)
                .filter(tarea -> !tarea.isArchivada())
                .sorted(Comparator.comparing(TareaData::getFechaPlanificada))
                .collect(Collectors.toList());

        List<PropuestaReajuste> propuestas = new ArrayList<>();
        if (pendientes.isEmpty()) {
            return propuestas;
        }

        UsuarioData usuario = usuarioService.findById(idUsuario);
        LocalTime horaInicio = usuario != null
                ? usuario.getHoraInicioJornada()
                : LocalTime.of(8, 0);
        LocalTime horaFin = usuario != null
                ? usuario.getHoraFinJornada()
                : LocalTime.of(22, 0);

        LocalDateTime momento = ahora != null ? ahora : LocalDateTime.now();
        LocalDate diaObjetivo = momento.toLocalDate();
        LocalDateTime cursor = momento.plusMinutes(BUFFER_MINUTOS);
        LocalDateTime inicioJornada = diaObjetivo.atTime(horaInicio);
        if (cursor.isBefore(inicioJornada)) {
            cursor = inicioJornada;
        }
        int duracionJornada = (int) Duration.between(horaInicio, horaFin).toMinutes();

        for (TareaData tarea : pendientes) {
            int duracion = tarea.getDuracionMinutos() != null
                    ? tarea.getDuracionMinutos()
                    : DURACION_POR_DEFECTO;
            LocalDateTime original = toLocalDateTime(tarea.getFechaPlanificada());
            Date fechaOriginal = new Date(tarea.getFechaPlanificada().getTime());

            if (duracion > duracionJornada) {
                propuestas.add(new PropuestaReajuste(tarea, fechaOriginal,
                        null, true, true));
                continue;
            }

            int diasBuscados = 0;
            while (true) {
                List<TareaData> ocupadas = tareaService.tareasPlanificadasDia(idUsuario, diaObjetivo)
                        .stream()
                        .filter(ocupada -> ocupada.getFechaPlanificada() != null)
                        .sorted(Comparator.comparing(TareaData::getFechaPlanificada))
                        .collect(Collectors.toList());

                boolean avanzado;
                do {
                    avanzado = false;
                    LocalDateTime finPropuesto = cursor.plusMinutes(duracion);
                    for (TareaData ocupada : ocupadas) {
                        LocalDateTime inicioOcupada = toLocalDateTime(ocupada.getFechaPlanificada());
                        int duracionOcupada = ocupada.getDuracionMinutos() != null
                                ? ocupada.getDuracionMinutos()
                                : DURACION_POR_DEFECTO;
                        LocalDateTime finOcupada = inicioOcupada.plusMinutes(duracionOcupada);
                        if (inicioOcupada.isBefore(finPropuesto) && finOcupada.isAfter(cursor)) {
                            cursor = finOcupada.plusMinutes(BUFFER_MINUTOS);
                            avanzado = true;
                            break;
                        }
                    }
                } while (avanzado);

                LocalDateTime finDia = diaObjetivo.atTime(horaFin);
                LocalDateTime fin = cursor.plusMinutes(duracion);
                if (!fin.isAfter(finDia)) {
                    propuestas.add(new PropuestaReajuste(tarea, fechaOriginal,
                            toDate(cursor), false));
                    cursor = fin.plusMinutes(BUFFER_MINUTOS);
                    break;
                }
                if (diasBuscados >= MAX_DIAS_BUSQUEDA) {
                    propuestas.add(new PropuestaReajuste(tarea, fechaOriginal,
                            null, true, true));
                    break;
                }
                diaObjetivo = diaObjetivo.plusDays(1);
                diasBuscados++;
                cursor = diaObjetivo.atTime(horaInicio);
            }
        }

        return propuestas;
    }

    @Transactional(readOnly = true)
    public ResumenRetraso calcularRetraso(Long idUsuario, LocalDate dia, LocalDateTime ahora) {
        LocalDateTime momento = ahora != null ? ahora : LocalDateTime.now();
        LocalDateTime ultimaFin = null;
        int tareasVencidas = 0;

        for (TareaData tarea : tareaService.tareasPlanificadasDia(idUsuario, dia)) {
            if (tarea.getEstado() == Estado.DONE || tarea.isArchivada()
                    || tarea.getFechaPlanificada() == null) {
                continue;
            }
            int duracion = tarea.getDuracionMinutos() != null
                    ? tarea.getDuracionMinutos()
                    : DURACION_POR_DEFECTO;
            LocalDateTime fin = toLocalDateTime(tarea.getFechaPlanificada()).plusMinutes(duracion);
            if (fin.isBefore(momento)) {
                tareasVencidas++;
                if (ultimaFin == null || fin.isAfter(ultimaFin)) {
                    ultimaFin = fin;
                }
            }
        }

        if (ultimaFin == null) {
            return new ResumenRetraso(0, 0);
        }
        int minutos = (int) Math.max(0, Duration.between(ultimaFin, momento).toMinutes());
        return new ResumenRetraso(minutos, tareasVencidas);
    }

    @Transactional
    public void aplicarReajuste(Long idUsuario, LocalDate dia, LocalDateTime ahora) {
        for (PropuestaReajuste propuesta : calcularReajuste(idUsuario, dia, ahora)) {
            if (propuesta.isSinHueco() || propuesta.getNuevaFecha() == null) {
                continue;
            }
            tareaService.planificarTarea(propuesta.getTarea().getId(), propuesta.getNuevaFecha());
        }
    }

    @Transactional
    public void aplicarReprogramacion(Long idUsuario, LocalDate dia, LocalDateTime ahora) {
        for (PropuestaReajuste propuesta : reprogramarPendientes(idUsuario, dia, ahora)) {
            if (propuesta.isSinHueco() || propuesta.getNuevaFecha() == null) {
                continue;
            }
            tareaService.planificarTarea(propuesta.getTarea().getId(), propuesta.getNuevaFecha());
        }
    }

    @Transactional
    public void aplicarReajusteManual(Long idUsuario, LocalDate diaOrigen,
            List<PropuestaReajusteForm> propuestas, LocalDateTime ahora) {
        UsuarioData usuario = usuarioService.findById(idUsuario);
        LocalTime horaInicio = usuario != null
                ? usuario.getHoraInicioJornada()
                : LocalTime.of(8, 0);
        LocalTime horaFin = usuario != null
                ? usuario.getHoraFinJornada()
                : LocalTime.of(22, 0);
        LocalDateTime momento = ahora != null ? ahora : LocalDateTime.now();
        int inicioJornada = horaInicio.getHour() * 60 + horaInicio.getMinute();
        int finJornada = horaFin.getHour() * 60 + horaFin.getMinute();
        int duracionJornada = finJornada - inicioJornada;

        List<Long> idsMovidos = new ArrayList<>();
        for (PropuestaReajusteForm propuesta : propuestas) {
            if (propuesta.isMover()) {
                idsMovidos.add(propuesta.getIdTarea());
            }
        }

        List<PropuestaReajusteForm> validas = new ArrayList<>();
        List<Intervalo> propuestos = new ArrayList<>();

        for (PropuestaReajusteForm propuesta : propuestas) {
            if (!propuesta.isMover()) {
                continue;
            }
            if (propuesta.getNuevaFecha() == null) {
                throw new ReajustePlanificadorServiceException(propuesta.getIdTarea(),
                        "No se ha aplicado ningún cambio: indica una fecha para la tarea.");
            }

            TareaData tarea = tareaService.findById(propuesta.getIdTarea());
            if (tarea == null || !idUsuario.equals(tarea.getUsuarioId())) {
                throw new ReajustePlanificadorServiceException(propuesta.getIdTarea(),
                        "No se ha aplicado ningún cambio: no existe la tarea indicada.");
            }
            if (tarea.getEstado() == Estado.DONE) {
                throw new ReajustePlanificadorServiceException(tarea.getId(),
                        "No se ha aplicado ningún cambio: la tarea ya está terminada.");
            }
            if (tarea.getFechaPlanificada() == null
                    || !toLocalDateTime(tarea.getFechaPlanificada()).toLocalDate().equals(diaOrigen)) {
                throw new ReajustePlanificadorServiceException(tarea.getId(),
                        "No se ha aplicado ningún cambio: la tarea no pertenece a ese día.");
            }

            LocalDateTime inicio = propuesta.getNuevaFecha();
            int duracion = tarea.getDuracionMinutos() != null
                    ? tarea.getDuracionMinutos()
                    : DURACION_POR_DEFECTO;
            LocalDateTime fin = inicio.plusMinutes(duracion);

            if (inicio.isBefore(momento)) {
                throw new ReajustePlanificadorServiceException(tarea.getId(),
                        "No se ha aplicado ningún cambio: \"" + tarea.getTitulo()
                                + "\" no puede estar en el pasado.");
            }
            if (duracion > duracionJornada
                    || inicio.toLocalTime().getHour() * 60 + inicio.toLocalTime().getMinute() < inicioJornada
                    || !fin.toLocalDate().equals(inicio.toLocalDate())
                    || fin.toLocalTime().getHour() * 60 + fin.toLocalTime().getMinute() > finJornada) {
                throw new ReajustePlanificadorServiceException(tarea.getId(),
                        "No se ha aplicado ningún cambio: \"" + tarea.getTitulo()
                                + "\" queda fuera de tu horario " + horaInicio + "–" + horaFin + ".");
            }

            for (TareaData existente : tareaService.tareasPlanificadasDia(idUsuario, inicio.toLocalDate())) {
                if (existente.getFechaPlanificada() == null
                        || idsMovidos.contains(existente.getId())) {
                    continue;
                }
                LocalDateTime inicioExistente = toLocalDateTime(existente.getFechaPlanificada());
                int duracionExistente = existente.getDuracionMinutos() != null
                        ? existente.getDuracionMinutos()
                        : DURACION_POR_DEFECTO;
                LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);
                if (inicio.isBefore(finExistente) && fin.isAfter(inicioExistente)) {
                    throw new ReajustePlanificadorServiceException(tarea.getId(),
                            "No se ha aplicado ningún cambio: \"" + tarea.getTitulo()
                                    + "\" se solapa con \"" + existente.getTitulo() + "\".");
                }
            }

            for (Intervalo anterior : propuestos) {
                if (inicio.isBefore(anterior.fin) && fin.isAfter(anterior.inicio)) {
                    throw new ReajustePlanificadorServiceException(tarea.getId(),
                            "No se ha aplicado ningún cambio: \"" + tarea.getTitulo()
                                    + "\" se solapa con \"" + anterior.titulo + "\".");
                }
            }

            propuestos.add(new Intervalo(inicio, fin, tarea.getTitulo()));
            validas.add(propuesta);
        }

        for (PropuestaReajusteForm propuesta : validas) {
            tareaService.planificarTarea(propuesta.getIdTarea(),
                    toDate(propuesta.getNuevaFecha()));
        }
    }

    private static class Intervalo {
        private final LocalDateTime inicio;
        private final LocalDateTime fin;
        private final String titulo;

        private Intervalo(LocalDateTime inicio, LocalDateTime fin, String titulo) {
            this.inicio = inicio;
            this.fin = fin;
            this.titulo = titulo;
        }
    }

    private LocalDateTime toLocalDateTime(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private Date toDate(LocalDateTime fecha) {
        return Date.from(fecha.atZone(ZoneId.systemDefault()).toInstant());
    }
}
