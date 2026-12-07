package cl.luzescena.exception;

/**
 * Se lanza cuando un dato no cumple una regla de negocio (C7).
 * Es una excepción verificada: obliga a quien la usa a mostrar un mensaje descriptivo.
 */
public class ValidacionException extends Exception {

    private static final long serialVersionUID = 1L;

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
