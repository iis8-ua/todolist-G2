package madstodolist.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Autowired
    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void enviarConfirmacion(String destinatario, String enlaceConfirmacion) {
        String asunto = "Confirma tu cuenta en ToDoList";
        String texto = "Hola,\n\n"
                + "Gracias por registrarte en ToDoList.\n"
                + "Para activar tu cuenta, confirma tu correo pulsando este enlace:\n\n"
                + enlaceConfirmacion + "\n\n"
                + "Si no has creado esta cuenta, puedes ignorar este mensaje.\n";

        if (!mailEnabled || mailSender == null) {
            logger.info("Envío de correo deshabilitado. Enlace de confirmación para {}: {}", destinatario, enlaceConfirmacion);
            return;
        }

        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            if (mailFrom != null && !mailFrom.trim().isEmpty()) {
                mensaje.setFrom(mailFrom.trim());
            }
            mensaje.setTo(destinatario);
            mensaje.setSubject(asunto);
            mensaje.setText(texto);
            mailSender.send(mensaje);
            logger.info("Correo de confirmación enviado a {}", destinatario);
        } catch (Exception e) {
            logger.error("No se pudo enviar el correo de confirmación a {}", destinatario, e);
            throw new UsuarioServiceException("No se pudo enviar el correo de confirmación. Inténtalo más tarde.");
        }
    }
}
