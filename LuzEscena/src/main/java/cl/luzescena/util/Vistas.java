package cl.luzescena.util;

import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

/** Aplica la hoja de estilos propia (RF7) a ventanas y cuadros de diálogo. */
public final class Vistas {

    private static final String HOJA_ESTILOS = "/css/estilos.css";

    private Vistas() {
    }

    public static String hojaEstilos() {
        return Vistas.class.getResource(HOJA_ESTILOS).toExternalForm();
    }

    public static void aplicarEstilos(Scene escena) {
        escena.getStylesheets().add(hojaEstilos());
    }

    public static void aplicarEstilos(DialogPane panel) {
        panel.getStylesheets().add(hojaEstilos());
    }
}
