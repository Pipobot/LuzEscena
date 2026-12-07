package cl.luzescena.dao;

import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.model.ReservaIluminacion;

import java.util.List;

/** Acceso a datos de las solicitudes de iluminación (clave: código LUZ-0001). */
public interface ReservaDAO extends DAO<ReservaIluminacion, String> {

    /** Solicitudes que pertenecen a un organizador (relación 1:N). */
    List<ReservaIluminacion> buscarPorOrganizador(String codigoOrganizador) throws PersistenciaException;
}
