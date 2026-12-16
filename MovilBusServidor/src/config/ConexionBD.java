package config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fabrica de conexiones del servidor RMI de MovilBus.
 *
 * A diferencia de la version web clasica (que compartia una sola Connection
 * entre todos los usuarios), aqui cada llamada remota abre y cierra su propia
 * conexion. Esto evita condiciones de carrera entre los hilos del servidor RMI.
 *
 * Orden de precedencia de la configuracion:
 *   1. Propiedades del sistema: -Dmovilbus.db.server=...
 *   2. Variables de entorno:    MOVILBUS_DB_SERVER=...
 *   3. Archivo database.properties del classpath.
 */
public final class ConexionBD {

    private static final String DRIVER = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    private static final Properties PROPS = cargarPropiedades();

    private ConexionBD() {
    }

    private static Properties cargarPropiedades() {
        Properties p = new Properties();
        try (InputStream input = ConexionBD.class.getResourceAsStream("/config/database.properties")) {
            if (input != null) {
                p.load(input);
            }
        } catch (IOException e) {
            System.err.println("[MovilBus] No se pudo leer database.properties: " + e.getMessage());
        }
        return p;
    }

    private static String valor(String claveSistema, String claveEntorno, String claveArchivo, String defecto) {
        String valor = System.getProperty(claveSistema);
        if (valor == null || valor.isEmpty()) {
            valor = System.getenv(claveEntorno);
        }
        if (valor == null || valor.isEmpty()) {
            valor = PROPS.getProperty(claveArchivo);
        }
        return (valor == null || valor.isEmpty()) ? defecto : valor;
    }

    /** Crea una conexion nueva. El llamador es responsable de cerrarla. */
    public static Connection getConexion() throws SQLException {
        String server = valor("movilbus.db.server", "MOVILBUS_DB_SERVER", "db.server", "localhost");
        String name = valor("movilbus.db.name", "MOVILBUS_DB_NAME", "db.name", "MovilBusDB");
        String user = valor("movilbus.db.user", "MOVILBUS_DB_USER", "db.user", "sa");
        String password = valor("movilbus.db.password", "MOVILBUS_DB_PASSWORD", "db.password", "");

        String url = "jdbc:sqlserver://" + server + ";"
                + "databaseName=" + name + ";"
                + "encrypt=true;trustServerCertificate=true;"
                + "loginTimeout=10;";

        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontro el driver JDBC de SQL Server (mssql-jdbc).", e);
        }
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Se conserva por compatibilidad con el codigo heredado. Con conexiones
     * por llamada ya no hay una conexion compartida que cerrar.
     */
    @Deprecated
    public static void cerrarConexion() {
        // Sin efecto.
    }
}
