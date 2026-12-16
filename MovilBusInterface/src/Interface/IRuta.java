package Interface;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Servicio remoto para el mantenimiento de Rutas comerciales.
 */
public interface IRuta extends Remote {

    double obtenerDuracionRuta(int idRuta) throws RemoteException;

    List<Map<String, Object>> listarRutas() throws RemoteException;

    List<Map<String, Object>> listarRutasActivas() throws RemoteException;

    List<Map<String, Object>> listarCiudades() throws RemoteException;

    boolean insertar(int idOrigen, int idDestino, double duracion, double precioBase) throws RemoteException;

    boolean actualizar(int idRuta, int idOrigen, int idDestino, double duracion,
                       double precioBase, String estado) throws RemoteException;

    boolean eliminarLogico(int idRuta) throws RemoteException;
}
