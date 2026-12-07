package cl.luzescena.model;

/** Montaje de un FocoLED con su tarifa por watt y jornada (C2). */
public enum MontajeFoco {

    BASICO("Básico", 50),
    REFORZADO("Reforzado", 150);

    private final String etiqueta;
    private final int tarifa;

    MontajeFoco(String etiqueta, int tarifa) {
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
