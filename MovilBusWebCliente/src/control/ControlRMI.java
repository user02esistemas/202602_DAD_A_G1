package control;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Base de todos los controles web. Ubica el registro RMI usando:
 *   1. -Dmovilbus.rmi.host / -Dmovilbus.rmi.port
 *   2. MOVILBUS_RMI_HOST / MOVILBUS_RMI_PORT
 *   3. rmi.properties del classpath
 *   4. 127.0.0.1 : 3239
 */
public abstract class ControlRMI {

    public static final String HOST_DEFECTO = "127.0.0.1";
    public static final int PUERTO_DEFECTO = 3239;

    public static String host() {
        return valor("movilbus.rmi.host", "MOVILBUS_RMI_HOST", "rmi.host", HOST_DEFECTO);
    }

    public static int puerto() {
        String v = valor("movilbus.rmi.port", "MOVILBUS_RMI_PORT", "rmi.port", String.valueOf(PUERTO_DEFECTO));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return PUERTO_DEFECTO;
        }
    }

    private static String valor(String prop, String env, String archivo, String defecto) {
        String v = System.getProperty(prop);
        if (v == null || v.isEmpty()) {
            v = System.getenv(env);
        }
        if (v == null || v.isEmpty()) {
            try (java.io.InputStream in = ControlRMI.class.getResourceAsStream("/rmi.properties")) {
                if (in != null) {
                    java.util.Properties p = new java.util.Properties();
                    p.load(in);
                    v = p.getProperty(archivo);
                }
            } catch (Exception e) {
                // Se usa el valor por defecto.
            }
        }
        return (v == null || v.isEmpty()) ? defecto : v;
    }

    protected static <T extends Remote> T buscar(String nombre, Class<T> tipo) throws RemoteException {
        Registry registro = LocateRegistry.getRegistry(host(), puerto());
        try {
            return tipo.cast(registro.lookup(nombre));
        } catch (java.rmi.NotBoundException e) {
            throw new RemoteException("El servicio RMI '" + nombre + "' no esta publicado.", e);
        }
    }

    protected static ControlException sinConexion(RemoteException e) {
        return new ControlException("No se pudo conectar con el servidor RMI de MovilBus ("
                + host() + ":" + puerto() + "). Verifique que MovilBusServidor este en ejecucion.", e);
    }
}
