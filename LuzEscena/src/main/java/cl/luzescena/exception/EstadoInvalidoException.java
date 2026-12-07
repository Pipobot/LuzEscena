package cl.luzescena.exception;

/**
 * Se lanza cuando se viola la variante R1: solo se puede avanzar al estado siguiente
 * y una solicitud Finalizada no puede editarse ni eliminarse.
 */
public class EstadoInvalidoException extends ValidacionException {

    private static final long serialVersionUID = 1L;

    public EstadoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
