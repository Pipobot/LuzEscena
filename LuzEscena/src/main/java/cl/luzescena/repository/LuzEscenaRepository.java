package cl.luzescena.repository;

import cl.luzescena.dao.OrganizadorDAO;
import cl.luzescena.dao.ReservaDAO;
import cl.luzescena.exception.CodigoDuplicadoException;
import cl.luzescena.exception.EstadoInvalidoException;
import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.Organizador;
import cl.luzescena.model.ReservaIluminacion;

import java.util.List;
import java.util.Optional;

/**
 * Centraliza las operaciones del sistema. Los controladores hablan solo con esta clase.
 * Depende de los contratos DAO (interfaces), no de sus implementaciones: el DAO concreto
 * se inyecta por el constructor.
 */
public class LuzEscenaRepository {

    private final ReservaDAO reservaDAO;
    private final OrganizadorDAO organizadorDAO;

    public LuzEscenaRepository(ReservaDAO reservaDAO, OrganizadorDAO organizadorDAO) {
        this.reservaDAO = reservaDAO;
        this.organizadorDAO = organizadorDAO;
    }

    // ------------------------------------------------------------------ consultas

    public List<ReservaIluminacion> listarSolicitudes() throws PersistenciaException {
        return reservaDAO.listarTodos();
    }

    public List<Organizador> listarOrganizadores() throws PersistenciaException {
        return organizadorDAO.listarTodos();
    }

    /** Sobrecarga 1: búsqueda de una solicitud por su código. */
    public Optional<ReservaIluminacion> buscar(String codigo) throws PersistenciaException {
        return reservaDAO.buscarPorCodigo(codigo);
    }

    /** Sobrecarga 2: búsqueda de las solicitudes de una entidad relacionada. */
    public List<ReservaIluminacion> buscar(Organizador organizador) throws PersistenciaException {
        return reservaDAO.buscarPorOrganizador(organizador.getCodigo());
    }

    /** Propone el siguiente código LUZ- libre (el usuario puede cambiarlo). */
    public String sugerirCodigoReserva() throws PersistenciaException {
        int mayor = 0;
        for (ReservaIluminacion solicitud : reservaDAO.listarTodos()) {
            mayor = Math.max(mayor, numeroDe(solicitud.getCodigo()));
        }
        return formatearCodigo("LUZ-", mayor + 1);
    }

    /** Propone el siguiente código ENT- libre (el usuario puede cambiarlo). */
    public String sugerirCodigoOrganizador() throws PersistenciaException {
        int mayor = 0;
        for (Organizador organizador : organizadorDAO.listarTodos()) {
            mayor = Math.max(mayor, numeroDe(organizador.getCodigo()));
        }
        return formatearCodigo("ENT-", mayor + 1);
    }

    // ------------------------------------------------------------------ registrar

    /**
     * Registra una solicitud nueva (RF1). Si el organizador es nuevo, se registra primero;
     * si la solicitud no se puede guardar, ese organizador se revierte para no dejar datos huérfanos.
     */
    public void registrar(ReservaIluminacion solicitud, boolean organizadorNuevo)
            throws ValidacionException, PersistenciaException {
        if (reservaDAO.buscarPorCodigo(solicitud.getCodigo()).isPresent()) {
            throw new CodigoDuplicadoException("Ya existe una solicitud con el código " + solicitud.getCodigo() + ".");
        }
        asegurarOrganizador(solicitud.getOrganizador(), organizadorNuevo);
        try {
            reservaDAO.insertar(solicitud);
        } catch (PersistenciaException e) {
            revertirOrganizadorNuevo(solicitud.getOrganizador(), organizadorNuevo);
            throw e;
        }
    }

    // ------------------------------------------------------------------ editar

    /**
     * Guarda los cambios de una solicitud existente (RF4).
     * R1: una solicitud Finalizada no puede editarse y el estado solo puede avanzar al siguiente.
     */
    public void actualizar(ReservaIluminacion editada, boolean organizadorNuevo)
            throws ValidacionException, PersistenciaException {
        ReservaIluminacion guardada = obtenerExistente(editada.getCodigo());
        if (guardada.getEstado().esFinal()) {
            throw new EstadoInvalidoException("La solicitud " + guardada.getCodigo()
                    + " está Finalizada y no puede editarse.");
        }
        guardada.cambiarEstado(editada.getEstado());   // lanza EstadoInvalidoException si se salta un estado o retrocede

        asegurarOrganizador(editada.getOrganizador(), organizadorNuevo);
        try {
            reservaDAO.actualizar(editada);
        } catch (PersistenciaException e) {
            revertirOrganizadorNuevo(editada.getOrganizador(), organizadorNuevo);
            throw e;
        }
    }

    /** R1: avanza la solicitud al estado siguiente y devuelve la solicitud actualizada. */
    public ReservaIluminacion avanzarEstado(String codigo) throws ValidacionException, PersistenciaException {
        ReservaIluminacion solicitud = obtenerExistente(codigo);
        solicitud.avanzarEstado();                     // lanza EstadoInvalidoException si ya está Finalizada
        reservaDAO.actualizar(solicitud);
        return solicitud;
    }

    // ------------------------------------------------------------------ eliminar

    /** Elimina una solicitud (RF5). R1: una solicitud Finalizada no puede eliminarse. */
    public void eliminar(String codigo) throws ValidacionException, PersistenciaException {
        ReservaIluminacion guardada = obtenerExistente(codigo);
        if (guardada.getEstado().esFinal()) {
            throw new EstadoInvalidoException("La solicitud " + codigo + " está Finalizada y no puede eliminarse.");
        }
        reservaDAO.eliminar(codigo);
    }

    // ------------------------------------------------------------------ apoyo

    private ReservaIluminacion obtenerExistente(String codigo) throws ValidacionException, PersistenciaException {
        return reservaDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ValidacionException("La solicitud " + codigo + " ya no existe en la base de datos."));
    }

    /** Verifica que el organizador exista, o lo registra si fue creado durante el ingreso. */
    private void asegurarOrganizador(Organizador organizador, boolean nuevo)
            throws ValidacionException, PersistenciaException {
        boolean existe = organizadorDAO.buscarPorCodigo(organizador.getCodigo()).isPresent();
        if (nuevo) {
            if (existe) {
                throw new CodigoDuplicadoException("Ya existe un organizador con el código " + organizador.getCodigo() + ".");
            }
            organizadorDAO.insertar(organizador);
        } else if (!existe) {
            throw new ValidacionException("El organizador " + organizador.getCodigo()
                    + " no existe. Seleccione uno existente o regístrelo como nuevo.");
        }
    }

    private void revertirOrganizadorNuevo(Organizador organizador, boolean nuevo) {
        if (nuevo) {
            try {
                organizadorDAO.eliminar(organizador.getCodigo());
            } catch (PersistenciaException ignorada) {
                System.err.println("No se pudo revertir el organizador " + organizador.getCodigo());
            }
        }
    }

    private static int numeroDe(String codigo) {
        return Integer.parseInt(codigo.substring(4));
    }

    private static String formatearCodigo(String prefijo, int numero) {
        return numero > 9999 ? "" : String.format("%s%04d", prefijo, numero);
    }
}
