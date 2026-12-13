package madstodolist.service;

public class ReajustePlanificadorServiceException extends RuntimeException {

    private final Long idTarea;

    public ReajustePlanificadorServiceException(String message) {
        this(null, message);
    }

    public ReajustePlanificadorServiceException(Long idTarea, String message) {
        super(message);
        this.idTarea = idTarea;
    }

    public Long getIdTarea() {
        return idTarea;
    }
}
