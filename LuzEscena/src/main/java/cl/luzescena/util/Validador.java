package cl.luzescena.util;

import cl.luzescena.exception.ValidacionException;

import java.util.regex.Pattern;

/**
 * Reglas de validación del negocio (C7). Cada método devuelve el valor normalizado
 * (sin espacios sobrantes) o lanza una ValidacionException con un mensaje descriptivo.
 */
public final class Validador {

    public static final int JORNADAS_MIN = 1;
    public static final int JORNADAS_MAX = 100;
    public static final int POTENCIA_MIN = 1;
    public static final int POTENCIA_MAX = 500;

    private static final Pattern CODIGO_RESERVA = Pattern.compile("^LUZ-\\d{4}$");
    private static final Pattern CODIGO_ORGANIZADOR = Pattern.compile("^ENT-\\d{4}$");
    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    private Validador() {
    }

    public static String codigoReserva(String codigo) throws ValidacionException {
        String limpio = textoObligatorio(codigo, "El código de la solicitud");
        if (!CODIGO_RESERVA.matcher(limpio).matches()) {
            throw new ValidacionException("El código de la solicitud no es válido: debe ser LUZ- seguido de cuatro dígitos (por ejemplo LUZ-0001).");
        }
        return limpio;
    }

    public static String codigoOrganizador(String codigo) throws ValidacionException {
        String limpio = textoObligatorio(codigo, "El código del organizador");
        if (!CODIGO_ORGANIZADOR.matcher(limpio).matches()) {
            throw new ValidacionException("El código del organizador no es válido: debe ser ENT- seguido de cuatro dígitos (por ejemplo ENT-0001).");
        }
        return limpio;
    }

    public static String correo(String correo) throws ValidacionException {
        String limpio = textoObligatorio(correo, "El correo del organizador");
        if (limpio.length() > 120 || !CORREO.matcher(limpio).matches()) {
            throw new ValidacionException("El correo del organizador no tiene un formato válido (por ejemplo contacto@empresa.example.com).");
        }
        return limpio;
    }

    /**
     * Valida que un texto no sea nulo ni vacío.
     *
     * @param campo nombre del campo, con artículo, para armar el mensaje ("La descripción")
     */
    public static String textoObligatorio(String valor, String campo) throws ValidacionException {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo + " es obligatorio y no puede estar vacío.");
        }
        return valor.trim();
    }

    public static String textoObligatorio(String valor, String campo, int largoMaximo) throws ValidacionException {
        String limpio = textoObligatorio(valor, campo);
        if (limpio.length() > largoMaximo) {
            throw new ValidacionException(campo + " no puede superar los " + largoMaximo + " caracteres.");
        }
        return limpio;
    }

    public static int jornadas(int cantidad) throws ValidacionException {
        if (cantidad < JORNADAS_MIN || cantidad > JORNADAS_MAX) {
            throw new ValidacionException("La cantidad de jornadas debe estar entre " + JORNADAS_MIN + " y " + JORNADAS_MAX + ".");
        }
        return cantidad;
    }

    public static int potencia(int watts) throws ValidacionException {
        if (watts < POTENCIA_MIN || watts > POTENCIA_MAX) {
            throw new ValidacionException("La potencia debe estar entre " + POTENCIA_MIN + " y " + POTENCIA_MAX + " watts.");
        }
        return watts;
    }

    public static <T> T objetoObligatorio(T valor, String mensaje) throws ValidacionException {
        if (valor == null) {
            throw new ValidacionException(mensaje);
        }
        return valor;
    }

    /** Convierte un texto a entero informando un mensaje claro si no es un número. */
    public static int entero(String texto, String campo) throws ValidacionException {
        String limpio = textoObligatorio(texto, campo);
        try {
            return Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new ValidacionException(campo + " debe ser un número entero.");
        }
    }
}
