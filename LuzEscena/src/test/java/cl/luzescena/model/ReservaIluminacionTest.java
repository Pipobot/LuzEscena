package cl.luzescena.model;

import cl.luzescena.exception.EstadoInvalidoException;
import cl.luzescena.exception.ValidacionException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservaIluminacionTest {

    private Organizador organizador() throws ValidacionException {
        return new Organizador("ENT-0001", "Productora Aurora", "contacto@aurora.example.com");
    }

    // ------------------------------------------------------------ ejemplos de la sección 4

    @Test
    void focoLedReforzadoCalculaTresMil() throws ValidacionException {
        FocoLED foco = new FocoLED("LUZ-0001", "Escenario principal", 2, organizador(), 10, MontajeFoco.REFORZADO);
        assertEquals(3000, foco.calcularValor());
    }

    @Test
    void focoLedBasicoUsaTarifaCincuenta() throws ValidacionException {
        FocoLED foco = new FocoLED("LUZ-0003", "Pasarela", 5, organizador(), 250, MontajeFoco.BASICO);
        assertEquals(62500, foco.calcularValor());
    }

    @Test
    void proyectorFullHdTripodeCalculaDoceMil() throws ValidacionException {
        Proyector proyector = new Proyector("LUZ-0002", "Video en sala", 3, organizador(),
                ResolucionProyector.FULL_HD, SoporteProyector.TRIPODE);
        assertEquals(12000, proyector.calcularValor());
    }

    @Test
    void proyectorHdMesaNoTieneRecargo() throws ValidacionException {
        Proyector proyector = new Proyector("LUZ-0004", "Charla", 1, organizador(),
                ResolucionProyector.HD, SoporteProyector.MESA);
        assertEquals(2000, proyector.calcularValor());
    }

    @Test
    void sumaPolimorficaSobreColeccionTipada() throws ValidacionException {
        List<ReservaIluminacion> solicitudes = new ArrayList<>();
        solicitudes.add(new FocoLED("LUZ-0001", "Escenario principal", 2, organizador(), 10, MontajeFoco.REFORZADO));
        solicitudes.add(new Proyector("LUZ-0002", "Video en sala", 3, organizador(),
                ResolucionProyector.FULL_HD, SoporteProyector.TRIPODE));
        assertEquals(15000, ReservaIluminacion.calcularValorTotal(solicitudes));
    }

    // ------------------------------------------------------------ validaciones (C7)

    @Test
    void rechazaCodigoInvalido() throws ValidacionException {
        Organizador org = organizador();
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-12", "Descripción", 1, org, 10, MontajeFoco.BASICO));
        assertThrows(ValidacionException.class, () -> new FocoLED("ABC-0001", "Descripción", 1, org, 10, MontajeFoco.BASICO));
        assertThrows(ValidacionException.class, () -> new FocoLED("", "Descripción", 1, org, 10, MontajeFoco.BASICO));
    }

    @Test
    void rechazaDescripcionVacia() throws ValidacionException {
        Organizador org = organizador();
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "   ", 1, org, 10, MontajeFoco.BASICO));
    }

    @Test
    void rechazaJornadasFueraDeRango() throws ValidacionException {
        Organizador org = organizador();
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "Descripción", 0, org, 10, MontajeFoco.BASICO));
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "Descripción", 101, org, 10, MontajeFoco.BASICO));
        assertEquals(100, new FocoLED("LUZ-0001", "Descripción", 100, org, 10, MontajeFoco.BASICO).getCantidadJornadas());
    }

    @Test
    void rechazaPotenciaFueraDeRango() throws ValidacionException {
        Organizador org = organizador();
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "Descripción", 1, org, 0, MontajeFoco.BASICO));
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "Descripción", 1, org, 501, MontajeFoco.BASICO));
    }

    @Test
    void rechazaOpcionesNulas() throws ValidacionException {
        Organizador org = organizador();
        assertThrows(ValidacionException.class, () -> new FocoLED("LUZ-0001", "Descripción", 1, org, 10, null));
        assertThrows(ValidacionException.class, () -> new Proyector("LUZ-0001", "Descripción", 1, org, null, SoporteProyector.MESA));
        assertThrows(ValidacionException.class, () -> new Proyector("LUZ-0001", "Descripción", 1, org, ResolucionProyector.HD, null));
    }

    @Test
    void organizadorValidaCodigoNombreYCorreo() {
        assertThrows(ValidacionException.class, () -> new Organizador("ENT-1", "Nombre", "a@b.cl"));
        assertThrows(ValidacionException.class, () -> new Organizador("ENT-0001", "", "a@b.cl"));
        assertThrows(ValidacionException.class, () -> new Organizador("ENT-0001", "Nombre", ""));
        assertThrows(ValidacionException.class, () -> new Organizador("ENT-0001", "Nombre", "correo-sin-arroba"));
        assertThrows(ValidacionException.class, () -> new Organizador("ENT-0001", "Nombre", "a@b"));
    }

    // ------------------------------------------------------------ estados (C6 y R1)

    @Test
    void todaSolicitudNuevaIniciaPendiente() throws ValidacionException {
        FocoLED foco = new FocoLED("LUZ-0001", "Escenario", 1, organizador(), 10, MontajeFoco.BASICO);
        assertEquals(EstadoSolicitud.PENDIENTE, foco.getEstado());
    }

    @Test
    void estadoAvanzaEnSecuenciaYSeBloqueaAlFinal() throws ValidacionException, EstadoInvalidoException {
        FocoLED foco = new FocoLED("LUZ-0001", "Escenario", 1, organizador(), 10, MontajeFoco.BASICO);
        foco.avanzarEstado();
        assertEquals(EstadoSolicitud.EN_PROCESO, foco.getEstado());
        foco.avanzarEstado();
        assertEquals(EstadoSolicitud.FINALIZADA, foco.getEstado());
        assertThrows(EstadoInvalidoException.class, foco::avanzarEstado);
    }

    @Test
    void noSePuedeSaltarNiRetrocederDeEstado() throws ValidacionException, EstadoInvalidoException {
        FocoLED foco = new FocoLED("LUZ-0001", "Escenario", 1, organizador(), 10, MontajeFoco.BASICO);
        assertThrows(EstadoInvalidoException.class, () -> foco.cambiarEstado(EstadoSolicitud.FINALIZADA));
        foco.cambiarEstado(EstadoSolicitud.EN_PROCESO);
        assertThrows(EstadoInvalidoException.class, () -> foco.cambiarEstado(EstadoSolicitud.PENDIENTE));
    }

    // ------------------------------------------------------------ búsqueda y resumen

    @Test
    void coincidePorCodigoONombreDelOrganizador() throws ValidacionException {
        FocoLED foco = new FocoLED("LUZ-0007", "Escenario", 1, organizador(), 10, MontajeFoco.BASICO);
        assertTrue(foco.coincideCon("0007"));
        assertTrue(foco.coincideCon("luz-0007"));
        assertTrue(foco.coincideCon("aurora"));
        assertTrue(foco.coincideCon(""));
        assertFalse(foco.coincideCon("costa"));
    }

    @Test
    void elResumenIncluyeLosDatosEspecificosDelSubtipo() throws ValidacionException {
        FocoLED foco = new FocoLED("LUZ-0001", "Escenario", 2, organizador(), 10, MontajeFoco.REFORZADO);
        Proyector proyector = new Proyector("LUZ-0002", "Video", 3, organizador(), ResolucionProyector.FULL_HD, SoporteProyector.TRIPODE);
        assertTrue(foco.obtenerResumen().contains("10 W"));
        assertTrue(foco.obtenerResumen().contains("$3.000"));
        assertTrue(proyector.obtenerResumen().contains("Full HD"));
        assertTrue(proyector.obtenerResumen().contains("$12.000"));
    }
}
