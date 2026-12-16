package Interface;

import model.Conductor;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Servicio remoto para el mantenimiento de Conductores.
 */
public interface IConductor extends Remote {

    List<Conductor> listarConductoresDisponibles() throws RemoteException;

    List<Conductor> listarConductores() throws RemoteException;

    Conductor obtenerPorId(int id) throws RemoteException;

    boolean insertar(Conductor conductor) throws RemoteException;

    boolean actualizar(Conductor conductor) throws RemoteException;

    boolean eliminarLogico(int idConductor) throws RemoteException;
}
