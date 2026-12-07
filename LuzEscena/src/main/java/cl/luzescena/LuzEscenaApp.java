package cl.luzescena;

import cl.luzescena.config.ConexionBD;
import cl.luzescena.controller.PrincipalController;
import cl.luzescena.dao.OrganizadorDAO;
import cl.luzescena.dao.ReservaDAO;
import cl.luzescena.dao.impl.OrganizadorDAOMySQL;
import cl.luzescena.dao.impl.ReservaDAOMySQL;
import cl.luzescena.repository.LuzEscenaRepository;
import cl.luzescena.util.Vistas;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Clase de inicio: arma las dependencias (conexión → DAO → Repository), carga la vista principal
 * y entrega el Repository al controlador.
 */
public class LuzEscenaApp extends Application {

    @Override
    public void start(Stage escenario) throws IOException {
        // Composición de dependencias: el Repository recibe los DAO por sus interfaces.
        ConexionBD conexion = new ConexionBD();
        ReservaDAO reservaDAO = new ReservaDAOMySQL(conexion);
        OrganizadorDAO organizadorDAO = new OrganizadorDAOMySQL(conexion);
        LuzEscenaRepository repository = new LuzEscenaRepository(reservaDAO, organizadorDAO);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/principal.fxml"));
        Parent raiz = cargador.load();
        PrincipalController controlador = cargador.getController();

        Scene escena = new Scene(raiz);
        Vistas.aplicarEstilos(escena);

        escenario.setTitle("LuzEscena · Gestión de solicitudes de iluminación");
        escenario.setScene(escena);
        escenario.setMinWidth(900);
        escenario.setMinHeight(560);
        escenario.show();

        // Se inyecta después de mostrar la ventana para que un error de conexión se vea sobre ella.
        controlador.setRepository(repository);
    }
}
