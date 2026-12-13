package madstodolist.service;

public class ProyectoServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ProyectoServiceException(String mensaje) {
        super(mensaje);
    }
}
