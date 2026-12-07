package cl.luzescena.model;

/** Resolución de un Proyector con su tarifa por jornada (C2). */
public enum ResolucionProyector {

    HD("HD", 2000),
    FULL_HD("Full HD", 3500);

    private final String etiqueta;
    private final int tarifa;

    ResolucionProyector(String etiqueta, int tarifa) {
        this.etiqueta = etiqueta;
        this.tarifa = tarifa;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getTarifa() {
        return tarifa;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
