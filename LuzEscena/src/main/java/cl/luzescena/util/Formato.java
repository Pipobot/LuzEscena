package cl.luzescena.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Utilidades de formato para mostrar valores en pesos chilenos. */
public final class Formato {

    private Formato() {
    }

    /** Ejemplo: 12000 → "$12.000". */
    public static String pesos(int valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setGroupingSeparator('.');
        return "$" + new DecimalFormat("#,##0", simbolos).format(valor);
    }
}
