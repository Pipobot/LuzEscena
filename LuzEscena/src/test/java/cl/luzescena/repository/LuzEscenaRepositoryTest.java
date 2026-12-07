package cl.luzescena.repository;

import cl.luzescena.dao.OrganizadorDAO;
import cl.luzescena.dao.ReservaDAO;
import cl.luzescena.exception.CodigoDuplicadoException;
import cl.luzescena.exception.EstadoInvalidoException;
import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.EstadoSolicitud;
import cl.luzescena.model.FocoLED;
import cl.luzescena.model.MontajeFoco;
import cl.luzescena.model.Organizador;
import cl.luzescena.model.ReservaIluminacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba el Repository con DAO falsos en memoria: demuestra que depende de las interfaces
 * y no de MySQL. Estos mapas existen solo dentro de las pruebas, nunca en la aplicación.
 */
class LuzEscenaRepositoryTest {

    private FakeOrganizadorDAO organizadores;
    private FakeReservaDAO reservas;
    private LuzEscenaRepository repository;
    private Organizador aurora;

    @BeforeEach
    void preparar() throws ValidacionException, PersistenciaException {
        organizadores = new FakeOrganizadorDAO();
        reservas = new FakeReservaDAO();
        repository = new LuzEscenaRepository(reservas, organizadores);
        aurora = new Organizador("ENT-0001", "Productora Aurora", "contacto@aurora.example.com");
        organizadores.insertar(aurora);
    }

    private FocoLED foco(String codigo, EstadoSolicitud estado) throws ValidacionException {
        return new FocoLED(codigo, "Escenario", 2, estado, aurora, 10, MontajeFoco.REFORZADO);
    }

    @Test
    void registraSolicitudConOrganizadorExistente() throws Exception {
        repository.registrar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE), false);
        assertEquals(1, repository.listarSolicitudes().size());
    }

    @Test
    void registraOrganizadorNuevoJuntoConLaSolicitud() throws Exception {
        Organizador nuevo = new Organizador("ENT-0002", "Eventos Costa Norte", "info@costanorte.example.com");
        repository.registrar(new FocoLED("LUZ-0001", "Escenario", 1, nuevo, 10, MontajeFoco.BASICO), true);
        assertEquals(2, repository.listarOrganizadores().size());
    }

    @Test
    void rechazaCodigoDeSolicitudDuplicado() throws Exception {
        repository.registrar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE), false);
        assertThrows(CodigoDuplicadoException.class, () -> repository.registrar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE), false));
    }

    @Test
    void rechazaOrganizadorNuevoConCodigoDuplicado() throws Exception {
        Organizador repetido = new Organizador("ENT-0001", "Otro nombre", "otro@example.com");
        FocoLED solicitud = new FocoLED("LUZ-0001", "Escenario", 1, repetido, 10, MontajeFoco.BASICO);
        assertThrows(CodigoDuplicadoException.class, () -> repository.registrar(solicitud, true));
    }

    @Test
    void rechazaOrganizadorExistenteQueNoExiste() throws Exception {
        Organizador fantasma = new Organizador("ENT-0099", "Fantasma", "f@example.com");
        FocoLED solicitud = new FocoLED("LUZ-0001", "Escenario", 1, fantasma, 10, MontajeFoco.BASICO);
        assertThrows(ValidacionException.class, () -> repository.registrar(solicitud, false));
    }

    @Test
    void siLaSolicitudFallaSeRevierteElOrganizadorNuevo() throws Exception {
        reservas.fallarAlInsertar = true;
        Organizador nuevo = new Organizador("ENT-0002", "Eventos Costa Norte", "info@costanorte.example.com");
        FocoLED solicitud = new FocoLED("LUZ-0001", "Escenario", 1, nuevo, 10, MontajeFoco.BASICO);
        assertThrows(PersistenciaException.class, () -> repository.registrar(solicitud, true));
        assertEquals(1, repository.listarOrganizadores().size());
    }

    @Test
    void r1UnaSolicitudFinalizadaNoSePuedeEditarNiEliminar() throws Exception {
        reservas.insertar(foco("LUZ-0003", EstadoSolicitud.FINALIZADA));
        assertThrows(EstadoInvalidoException.class, () -> repository.actualizar(foco("LUZ-0003", EstadoSolicitud.FINALIZADA), false));
        assertThrows(EstadoInvalidoException.class, () -> repository.eliminar("LUZ-0003"));
        assertEquals(1, repository.listarSolicitudes().size());
    }

    @Test
    void r1NoSePermiteSaltarDePendienteAFinalizada() throws Exception {
        reservas.insertar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE));
        assertThrows(EstadoInvalidoException.class, () -> repository.actualizar(foco("LUZ-0001", EstadoSolicitud.FINALIZADA), false));
        repository.actualizar(foco("LUZ-0001", EstadoSolicitud.EN_PROCESO), false);
        assertEquals(EstadoSolicitud.EN_PROCESO, repository.buscar("LUZ-0001").orElseThrow().getEstado());
    }

    @Test
    void r1AvanzarEstadoRecorreLaSecuenciaYSeDetieneEnFinalizada() throws Exception {
        reservas.insertar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE));
        assertEquals(EstadoSolicitud.EN_PROCESO, repository.avanzarEstado("LUZ-0001").getEstado());
        assertEquals(EstadoSolicitud.FINALIZADA, repository.avanzarEstado("LUZ-0001").getEstado());
        assertThrows(EstadoInvalidoException.class, () -> repository.avanzarEstado("LUZ-0001"));
    }

    @Test
    void eliminaUnaSolicitudPendiente() throws Exception {
        reservas.insertar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE));
        repository.eliminar("LUZ-0001");
        assertTrue(repository.listarSolicitudes().isEmpty());
    }

    @Test
    void sobrecargaDeBuscarPorCodigoYPorOrganizador() throws Exception {
        reservas.insertar(foco("LUZ-0001", EstadoSolicitud.PENDIENTE));
        reservas.insertar(foco("LUZ-0002", EstadoSolicitud.PENDIENTE));
        assertTrue(repository.buscar("LUZ-0001").isPresent());
        assertFalse(repository.buscar("LUZ-0009").isPresent());
        assertEquals(2, repository.buscar(aurora).size());
    }

    @Test
    void sugiereElSiguienteCodigoLibre() throws Exception {
        assertEquals("LUZ-0001", repository.sugerirCodigoReserva());
        reservas.insertar(foco("LUZ-0007", EstadoSolicitud.PENDIENTE));
        assertEquals("LUZ-0008", repository.sugerirCodigoReserva());
        assertEquals("ENT-0002", repository.sugerirCodigoOrganizador());
    }

    // ------------------------------------------------------------ DAO falsos

    private static class FakeOrganizadorDAO implements OrganizadorDAO {
        private final Map<String, Organizador> datos = new LinkedHashMap<>();

        @Override
        public void insertar(Organizador o) {
            datos.put(o.getCodigo(), o);
        }

        @Override
        public void actualizar(Organizador o) {
            datos.put(o.getCodigo(), o);
        }

        @Override
        public void eliminar(String codigo) {
            datos.remove(codigo);
        }

        @Override
        public Optional<Organizador> buscarPorCodigo(String codigo) {
            return Optional.ofNullable(datos.get(codigo));
        }

        @Override
        public List<Organizador> listarTodos() {
            return new ArrayList<>(datos.values());
        }
    }

    private static class FakeReservaDAO implements ReservaDAO {
        private final Map<String, ReservaIluminacion> datos = new LinkedHashMap<>();
        boolean fallarAlInsertar;

        @Override
        public void insertar(ReservaIluminacion r) throws PersistenciaException {
            if (fallarAlInsertar) {
                throw new PersistenciaException("Fallo simulado de la base de datos");
            }
            datos.put(r.getCodigo(), r);
        }

        @Override
        public void actualizar(ReservaIluminacion r) {
            datos.put(r.getCodigo(), r);
        }

        @Override
        public void eliminar(String codigo) {
            datos.remove(codigo);
        }

        @Override
        public Optional<ReservaIluminacion> buscarPorCodigo(String codigo) {
            return Optional.ofNullable(datos.get(codigo));
        }

        @Override
        public List<ReservaIluminacion> listarTodos() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public List<ReservaIluminacion> buscarPorOrganizador(String codigoOrganizador) {
            List<ReservaIluminacion> resultado = new ArrayList<>();
            for (ReservaIluminacion r : datos.values()) {
                if (r.getOrganizador().getCodigo().equals(codigoOrganizador)) {
                    resultado.add(r);
                }
            }
            return resultado;
        }
    }
}
