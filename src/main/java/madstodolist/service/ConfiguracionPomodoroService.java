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

    private ConfiguracionPomodoroData toData(ConfiguracionPomodoro configuracion) {
        ConfiguracionPomodoroData data = new ConfiguracionPomodoroData();
        data.setMinutosTrabajo(configuracion.getMinutosTrabajo());
        data.setMinutosDescanso(configuracion.getMinutosDescanso());
        data.setMinutosDescansoLargo(configuracion.getMinutosDescansoLargo());
        data.setPomodorosHastaDescansoLargo(configuracion.getPomodorosHastaDescansoLargo());
        return data;
    }
}
