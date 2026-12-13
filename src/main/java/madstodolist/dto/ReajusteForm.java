package madstodolist.dto;

import java.util.ArrayList;
import java.util.List;

public class ReajusteForm {

    private List<PropuestaReajusteForm> propuestas = new ArrayList<>();

    public List<PropuestaReajusteForm> getPropuestas() {
        return propuestas;
    }

    public void setPropuestas(List<PropuestaReajusteForm> propuestas) {
        this.propuestas = propuestas;
    }
}
