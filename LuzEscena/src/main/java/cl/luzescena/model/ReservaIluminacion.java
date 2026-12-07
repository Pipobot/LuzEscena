package cl.luzescena.model;

import cl.luzescena.exception.EstadoInvalidoException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.util.Validador;

import java.util.Collection;
import java.util.Locale;

/**
 * Elemento principal del negocio (C1): solicitud de iluminación para un evento.
 * Clase abstracta; cada subtipo (FocoLED, Proyector) incorpora dos atributos propios
 * y redefine calcularValor() (C2) y obtenerResumen() (C3).
 */
public abstract class ReservaIluminacion implements Resumible {

    private final String codigo;               // inmutable después del registro (C5)
    private String descripcion;
    private int cantidadJornadas;
    private EstadoSolicitud estado;
    private Organizador organizador;

    protected ReservaIluminacion(String codigo, String descripcion, int cantidadJornadas,
                                 EstadoSolicitud estado, Organizador organizador) throws ValidacionException {
        this.codigo = Validador.codigoReserva(codigo);
        this.descripcion = Validador.textoObligatorio(descripcion, "La descripción", 200);
        this.cantidadJornadas = Validador.jornadas(cantidadJornadas);
        this.estado = Validador.objetoObligatorio(estado, "El estado de la solicitud es obligatorio.");
        this.organizador = Validador.objetoObligatorio(organizador, "La solicitud debe tener un organizador.");
    }

    // ---------------------------------------------------------------- comportamiento

    /** Costo total en pesos chilenos (C2). Cada subtipo lo redefine. */
    public abstract int calcularValor();

    /** Tipo de la solicitud, usado por la tabla y por la persistencia. */
    public abstract TipoSolicitud getTipo();

    /**
     * Suma polimórfica: cada elemento de la colección calcula su valor según su subtipo.
     */
    public static int calcularValorTotal(Collection<? extends ReservaIluminacion> solicitudes) {
        int total = 0;
        for (ReservaIluminacion solicitud : solicitudes) {
            total += solicitud.calcularValor();
        }
        return total;
    }

    /** R1: avanza al estado siguiente; una solicitud Finalizada ya no puede cambiar. */
    public void avanzarEstado() throws EstadoInvalidoException {
        if (estado.esFinal()) {
            throw new EstadoInvalidoException("La solicitud " + codigo + " ya está Finalizada y no puede cambiar de estado.");
        }
        estado = estado.siguiente();
    }

    /** R1: solo acepta mantener el estado actual o pasar al inmediatamente siguiente. */
    public void cambiarEstado(EstadoSolicitud nuevo) throws EstadoInvalidoException {
        if (nuevo == estado) {
            return;
        }
        if (!estado.puedeAvanzarA(nuevo)) {
            throw new EstadoInvalidoException("Solo se puede avanzar de " + estado.getEtiqueta()
                    + " al estado siguiente (" + estado.siguiente().getEtiqueta() + "). No se permite pasar a "
                    + (nuevo == null ? "un estado vacío" : nuevo.getEtiqueta()) + ".");
        }
        estado = nuevo;
    }

    /** Búsqueda en tiempo real (RF3): coincide con el código o con el nombre del organizador. */
    public boolean coincideCon(String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String buscado = texto.trim().toLowerCase(Locale.ROOT);
        return codigo.toLowerCase(Locale.ROOT).contains(buscado)
                || organizador.getNombre().toLowerCase(Locale.ROOT).contains(buscado);
    }

    // ---------------------------------------------------------------- acceso

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) throws ValidacionException {
        this.descripcion = Validador.textoObligatorio(descripcion, "La descripción", 200);
    }

    public int getCantidadJornadas() {
        return cantidadJornadas;
    }

    public void setCantidadJornadas(int cantidadJornadas) throws ValidacionException {
        this.cantidadJornadas = Validador.jornadas(cantidadJornadas);
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public Organizador getOrganizador() {
        return organizador;
    }

    public void setOrganizador(Organizador organizador) throws ValidacionException {
        this.organizador = Validador.objetoObligatorio(organizador, "La solicitud debe tener un organizador.");
    }

    @Override
    public String toString() {
        return getTipo().getEtiqueta() + " " + codigo;
    }
}
