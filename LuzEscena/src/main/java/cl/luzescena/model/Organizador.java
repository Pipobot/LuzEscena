package cl.luzescena.model;

import cl.luzescena.exception.ValidacionException;
import cl.luzescena.util.Validador;

import java.util.Objects;

/**
 * Entidad relacionada (C4): un organizador de eventos con código único (ENT-0001),
 * nombre y correo ficticios. Un organizador puede tener cero o muchas solicitudes.
 */
public class Organizador {

    private final String codigo;
    private String nombre;
    private String correo;

    public Organizador(String codigo, String nombre, String correo) throws ValidacionException {
        this.codigo = Validador.codigoOrganizador(codigo);
        this.nombre = Validador.textoObligatorio(nombre, "El nombre del organizador", 100);
        this.correo = Validador.correo(correo);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) throws ValidacionException {
        this.nombre = Validador.textoObligatorio(nombre, "El nombre del organizador", 100);
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) throws ValidacionException {
        this.correo = Validador.correo(correo);
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Organizador that)) {
            return false;
        }
        return codigo.equals(that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return codigo + " · " + nombre;
    }
}
