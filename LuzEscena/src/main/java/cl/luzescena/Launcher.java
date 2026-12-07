package cl.luzescena;

import javafx.application.Application;

/**
 * Punto de entrada para ejecutar desde IntelliJ IDEA.
 *
 * Esta clase NO extiende Application a propósito: así JavaFX se puede ejecutar desde el classpath
 * sin el error "JavaFX runtime components are missing". En IntelliJ, ejecute esta clase.
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(LuzEscenaApp.class, args);
    }
}
