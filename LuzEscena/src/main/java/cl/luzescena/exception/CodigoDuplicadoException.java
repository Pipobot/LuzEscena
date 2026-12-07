package cl.luzescena.exception;

/** Se lanza cuando se intenta registrar un código (LUZ- o ENT-) que ya existe. */
public class CodigoDuplicadoException extends ValidacionException {

    private static final long serialVersionUID = 1L;

    public CodigoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
