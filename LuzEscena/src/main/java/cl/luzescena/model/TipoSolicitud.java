package cl.luzescena.model;

/** Tipos de solicitud disponibles (subtipos de ReservaIluminacion). */
public enum TipoSolicitud {

    FOCO_LED("FocoLED"),
    PROYECTOR("Proyector");

    private final String etiqueta;

    TipoSolicitud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
