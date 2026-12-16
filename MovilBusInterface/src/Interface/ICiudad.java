package Interface;

import model.Ciudad;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Servicio remoto para el mantenimiento de Ciudades.
 */
public interface ICiudad extends Remote {

    List<Ciudad> listarTodas() throws RemoteException;

    List<Ciudad> listarActivas() throws RemoteException;

    Ciudad obtenerPorId(int id) throws RemoteException;

    boolean insertar(Ciudad ciudad) throws RemoteException;

    boolean actualizar(Ciudad ciudad) throws RemoteException;

    boolean eliminarLogico(int idCiudad) throws RemoteException;
}
