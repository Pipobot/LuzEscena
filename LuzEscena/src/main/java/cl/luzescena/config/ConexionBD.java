package cl.luzescena.config;

import cl.luzescena.exception.PersistenciaException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class ConexionBD {

    private static final String ARCHIVO_CONFIG = "/db.properties";

    private String url;
    private String usuario;
    private String clave;
    private boolean configurada;

    public ConexionBD() {
    }

    public ConexionBD(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
        this.configurada = true;
    }

    /**
     * Returns an open database connection. The caller must close it.
     *
     * @return an open database connection
     * @throws SQLException if a connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        try {
            return new ConexionBD().abrir();
        } catch (PersistenciaException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    public Connection abrir() throws PersistenciaException {
        cargarConfiguracion();
        try {
            return DriverManager.getConnection(url, usuario, clave);
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo conectar con la base de datos. Verifique que MySQL esté en ejecución, "
                    + "que exista la base 'luzescena' y que los datos de db.properties sean correctos.", e);
        }
    }

    public static void cerrar(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException e) {
                System.err.println("No se pudo cerrar la conexión: " + e.getMessage());
            }
        }
    }

    private synchronized void cargarConfiguracion() throws PersistenciaException {
        if (configurada) {
            return;
        }
        Properties propiedades = new Properties();
        try (InputStream entrada = ConexionBD.class.getResourceAsStream(ARCHIVO_CONFIG)) {
            if (entrada != null) {
                propiedades.load(entrada);
            }
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo leer el archivo db.properties.", e);
        }

        url = valor("LUZ_DB_URL", propiedades.getProperty("db.url"));
        usuario = valor("LUZ_DB_USUARIO", propiedades.getProperty("db.usuario"));
        clave = valor("LUZ_DB_CLAVE", propiedades.getProperty("db.clave"));

        if (url == null || usuario == null) {
            throw new PersistenciaException("No se encontró la configuración de la base de datos.");
        }
        if (clave == null) {
            clave = "";
        }
        configurada = true;
    }

    private static String valor(String variableEntorno, String porDefecto) {
        String delEntorno = System.getenv(variableEntorno);
        return (delEntorno != null && !delEntorno.isBlank()) ? delEntorno : porDefecto;
    }
}
