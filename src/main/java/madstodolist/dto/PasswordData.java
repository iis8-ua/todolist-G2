package madstodolist.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

public class PasswordData implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "{NotBlank.passwordData.passwordActual}")
    private String passwordActual;

    @NotBlank(message = "{NotBlank.passwordData.passwordNueva}")
    @Size(min = 6, message = "{Size.passwordData.passwordNueva}")
    private String passwordNueva;

    @NotBlank(message = "{NotBlank.passwordData.passwordRepetida}")
    private String passwordRepetida;

    public String getPasswordActual() {
        return passwordActual;
    }

    public void setPasswordActual(String passwordActual) {
        this.passwordActual = passwordActual;
    }

    public String getPasswordNueva() {
        return passwordNueva;
    }

    public void setPasswordNueva(String passwordNueva) {
        this.passwordNueva = passwordNueva;
    }

    public String getPasswordRepetida() {
        return passwordRepetida;
    }

    public void setPasswordRepetida(String passwordRepetida) {
        this.passwordRepetida = passwordRepetida;
    }
}
