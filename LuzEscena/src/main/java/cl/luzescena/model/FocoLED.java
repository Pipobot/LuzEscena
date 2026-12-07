package cl.luzescena.model;

import cl.luzescena.exception.ValidacionException;
import cl.luzescena.util.Formato;
import cl.luzescena.util.Validador;

/**
 * Solicitud de un foco LED. Atributos propios: potencia en watts (1–500) y montaje.
 * Valor = jornadas × potencia × tarifa del montaje ($50 básico, $150 reforzado).
 */
public class FocoLED extends ReservaIluminacion implements Resumible {

    private int potenciaWatts;
    private MontajeFoco montaje;

    /** Constructor para una solicitud nueva: siempre inicia en Pendiente (C6). */
    public FocoLED(String codigo, String descripcion, int cantidadJornadas, Organizador organizador,
                   int potenciaWatts, MontajeFoco montaje) throws ValidacionException {
        this(codigo, descripcion, cantidadJornadas, EstadoSolicitud.PENDIENTE, organizador, potenciaWatts, montaje);
    }

    /** Constructor completo, usado al recuperar registros desde la base de datos. */
    public FocoLED(String codigo, String descripcion, int cantidadJornadas, EstadoSolicitud estado,
                   Organizador organizador, int potenciaWatts, MontajeFoco montaje) throws ValidacionException {
        super(codigo, descripcion, cantidadJornadas, estado, organizador);
        this.potenciaWatts = Validador.potencia(potenciaWatts);
        this.montaje = Validador.objetoObligatorio(montaje, "Debe seleccionar el montaje del foco.");
    }

    @Override
    public int calcularValor() {
        return getCantidadJornadas() * potenciaWatts * montaje.getTarifa();
    }

    @Override
    public TipoSolicitud getTipo() {
        return TipoSolicitud.FOCO_LED;
    }

    @Override
    public String obtenerResumen() {
        return "FocoLED " + getCodigo() + " · " + getDescripcion()
                + " · " + getCantidadJornadas() + " jornada(s) · " + potenciaWatts + " W, montaje " + montaje.getEtiqueta()
                + " · Organizador: " + getOrganizador().getNombre()
                + " · Estado: " + getEstado().getEtiqueta()
                + " · Valor: " + Formato.pesos(calcularValor());
    }

    public int getPotenciaWatts() {
        return potenciaWatts;
    }

    public void setPotenciaWatts(int potenciaWatts) throws ValidacionException {
        this.potenciaWatts = Validador.potencia(potenciaWatts);
    }

    public MontajeFoco getMontaje() {
        return montaje;
    }

    public void setMontaje(MontajeFoco montaje) throws ValidacionException {
        this.montaje = Validador.objetoObligatorio(montaje, "Debe seleccionar el montaje del foco.");
    }
}
