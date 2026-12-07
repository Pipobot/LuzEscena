package cl.luzescena.model;

import cl.luzescena.exception.ValidacionException;
import cl.luzescena.util.Formato;
import cl.luzescena.util.Validador;

/**
 * Solicitud de un proyector. Atributos propios: resolución (HD o Full HD) y soporte (mesa o trípode).
 * Valor = jornadas × (tarifa por resolución + recargo por soporte).
 */
public class Proyector extends ReservaIluminacion implements Resumible {

    private ResolucionProyector resolucion;
    private SoporteProyector soporte;

    /** Constructor para una solicitud nueva: siempre inicia en Pendiente (C6). */
    public Proyector(String codigo, String descripcion, int cantidadJornadas, Organizador organizador,
                     ResolucionProyector resolucion, SoporteProyector soporte) throws ValidacionException {
        this(codigo, descripcion, cantidadJornadas, EstadoSolicitud.PENDIENTE, organizador, resolucion, soporte);
    }

    /** Constructor completo, usado al recuperar registros desde la base de datos. */
    public Proyector(String codigo, String descripcion, int cantidadJornadas, EstadoSolicitud estado,
                     Organizador organizador, ResolucionProyector resolucion, SoporteProyector soporte) throws ValidacionException {
        super(codigo, descripcion, cantidadJornadas, estado, organizador);
        this.resolucion = Validador.objetoObligatorio(resolucion, "Debe seleccionar la resolución del proyector.");
        this.soporte = Validador.objetoObligatorio(soporte, "Debe seleccionar el soporte del proyector.");
    }

    @Override
    public int calcularValor() {
        return getCantidadJornadas() * (resolucion.getTarifa() + soporte.getRecargo());
    }

    @Override
    public TipoSolicitud getTipo() {
        return TipoSolicitud.PROYECTOR;
    }

    @Override
    public String obtenerResumen() {
        return "Proyector " + getCodigo() + " · " + getDescripcion()
                + " · " + getCantidadJornadas() + " jornada(s) · " + resolucion.getEtiqueta() + ", soporte " + soporte.getEtiqueta()
                + " · Organizador: " + getOrganizador().getNombre()
                + " · Estado: " + getEstado().getEtiqueta()
                + " · Valor: " + Formato.pesos(calcularValor());
    }

    public ResolucionProyector getResolucion() {
        return resolucion;
    }

    public void setResolucion(ResolucionProyector resolucion) throws ValidacionException {
        this.resolucion = Validador.objetoObligatorio(resolucion, "Debe seleccionar la resolución del proyector.");
    }

    public SoporteProyector getSoporte() {
        return soporte;
    }

    public void setSoporte(SoporteProyector soporte) throws ValidacionException {
        this.soporte = Validador.objetoObligatorio(soporte, "Debe seleccionar el soporte del proyector.");
    }
}
