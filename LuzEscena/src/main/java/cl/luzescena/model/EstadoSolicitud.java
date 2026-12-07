package cl.luzescena.model;

/**
 * Estados de una solicitud (C6): Pendiente → En proceso → Finalizada.
 */
public enum EstadoSolicitud {

    PENDIENTE("Pendiente", "fila-pendiente"),
    EN_PROCESO("En proceso", "fila-en-proceso"),
    FINALIZADA("Finalizada", "fila-finalizada");

    private final String etiqueta;
    private final String claseCss;

    EstadoSolicitud(String etiqueta, String claseCss) {
        this.etiqueta = etiqueta;
        this.claseCss = claseCss;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Clase CSS usada para dar un estilo distinto a cada estado en la tabla (I2). */
    public String getClaseCss() {
        return claseCss;
    }

    public boolean esFinal() {
        return this == FINALIZADA;
    }

    /** Estado siguiente en la secuencia; el estado final devuelve a sí mismo. */
    public EstadoSolicitud siguiente() {
        return switch (this) {
            case PENDIENTE -> EN_PROCESO;
            case EN_PROCESO, FINALIZADA -> FINALIZADA;
        };
    }

    /** R1: solo se permite pasar al estado inmediatamente siguiente. */
    public boolean puedeAvanzarA(EstadoSolicitud destino) {
        return !esFinal() && destino == siguiente();
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
