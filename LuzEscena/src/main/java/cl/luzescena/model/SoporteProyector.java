package cl.luzescena.model;

/** Soporte de un Proyector con su recargo por jornada (C2). */
public enum SoporteProyector {

    MESA("Mesa", 0),
    TRIPODE("Trípode", 500);

    private final String etiqueta;
    private final int recargo;

    SoporteProyector(String etiqueta, int recargo) {
        this.etiqueta = etiqueta;
        this.recargo = recargo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getRecargo() {
        return recargo;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
