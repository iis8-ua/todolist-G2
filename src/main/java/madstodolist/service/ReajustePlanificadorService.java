package madstodolist.service;

import madstodolist.dto.PropuestaReajuste;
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
                diaObjetivo = diaObjetivo.plusDays(1);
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

    private LocalDateTime toLocalDateTime(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private Date toDate(LocalDateTime fecha) {
        return Date.from(fecha.atZone(ZoneId.systemDefault()).toInstant());
    }
}
