package cl.luzescena.dao;

import cl.luzescena.exception.PersistenciaException;

import java.util.List;
import java.util.Optional;

/**
 * Contrato genérico de acceso a datos (no confundir con la interfaz de negocio Resumible).
 *
 * @param <T> tipo de la entidad
 * @param <K> tipo de su clave primaria
 */
public interface DAO<T, K> {

    void insertar(T entidad) throws PersistenciaException;

    void actualizar(T entidad) throws PersistenciaException;

    void eliminar(K clave) throws PersistenciaException;

    Optional<T> buscarPorCodigo(K clave) throws PersistenciaException;

    List<T> listarTodos() throws PersistenciaException;
}
