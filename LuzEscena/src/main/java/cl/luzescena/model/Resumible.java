package cl.luzescena.model;

/**
 * Interfaz de negocio (C3). No debe confundirse con la interfaz DAO:
 * esta define un comportamiento del dominio, la DAO define el acceso a datos.
 */
public interface Resumible {

    /** Entrega una descripción de la solicitud con sus datos específicos. */
    String obtenerResumen();
}
