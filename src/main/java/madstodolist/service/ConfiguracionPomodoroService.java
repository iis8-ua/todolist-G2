package madstodolist.service;

import madstodolist.dto.ConfiguracionPomodoroData;
import madstodolist.model.ConfiguracionPomodoro;
import madstodolist.model.Usuario;
import madstodolist.repository.ConfiguracionPomodoroRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionPomodoroService {

    @Autowired
    private ConfiguracionPomodoroRepository configuracionPomodoroRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public ConfiguracionPomodoroData obtenerConfiguracion(Long idUsuario) {
        ConfiguracionPomodoro configuracion = configuracionPomodoroRepository
                .findByUsuarioId(idUsuario)
                .orElse(null);
        if (configuracion == null) {
            return new ConfiguracionPomodoroData();
        }
        return toData(configuracion);
    }

    @Transactional
    public ConfiguracionPomodoroData guardarConfiguracion(Long idUsuario, Integer minutosTrabajo,
            Integer minutosDescanso, Integer minutosDescansoLargo,
            Integer pomodorosHastaDescansoLargo) {
        validar(minutosTrabajo, minutosDescanso, minutosDescansoLargo, pomodorosHastaDescansoLargo);

        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new ConfiguracionPomodoroServiceException("No existe el usuario " + idUsuario);
        }

        ConfiguracionPomodoro configuracion = configuracionPomodoroRepository
                .findByUsuarioId(idUsuario)
                .orElseGet(() -> new ConfiguracionPomodoro(usuario));

        configuracion.setMinutosTrabajo(minutosTrabajo);
        configuracion.setMinutosDescanso(minutosDescanso);
        configuracion.setMinutosDescansoLargo(minutosDescansoLargo);
        configuracion.setPomodorosHastaDescansoLargo(pomodorosHastaDescansoLargo);

        configuracion = configuracionPomodoroRepository.save(configuracion);
        return toData(configuracion);
    }

    private void validar(Integer minutosTrabajo, Integer minutosDescanso,
            Integer minutosDescansoLargo, Integer pomodorosHastaDescansoLargo) {
        if (minutosTrabajo == null || minutosTrabajo < 1 || minutosTrabajo > 120) {
            throw new ConfiguracionPomodoroServiceException(
                    "Los minutos de trabajo deben estar entre 1 y 120");
        }
        if (minutosDescanso == null || minutosDescanso < 1 || minutosDescanso > 60) {
            throw new ConfiguracionPomodoroServiceException(
                    "Los minutos de descanso deben estar entre 1 y 60");
        }
        if (minutosDescansoLargo == null || minutosDescansoLargo < 1 || minutosDescansoLargo > 120) {
            throw new ConfiguracionPomodoroServiceException(
                    "Los minutos de descanso largo deben estar entre 1 y 120");
        }
        if (pomodorosHastaDescansoLargo == null || pomodorosHastaDescansoLargo < 1
                || pomodorosHastaDescansoLargo > 12) {
            throw new ConfiguracionPomodoroServiceException(
                    "Los pomodoros hasta el descanso largo deben estar entre 1 y 12");
        }
    }

    private ConfiguracionPomodoroData toData(ConfiguracionPomodoro configuracion) {
        ConfiguracionPomodoroData data = new ConfiguracionPomodoroData();
        data.setMinutosTrabajo(configuracion.getMinutosTrabajo());
        data.setMinutosDescanso(configuracion.getMinutosDescanso());
        data.setMinutosDescansoLargo(configuracion.getMinutosDescansoLargo());
        data.setPomodorosHastaDescansoLargo(configuracion.getPomodorosHastaDescansoLargo());
        return data;
    }
}
