package Interface;

import model.Bus;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Servicio remoto para el mantenimiento de Buses.
 * Al registrar una unidad el servidor genera la plantilla de asientos.
 */
public interface IBus extends Remote {

    List<Bus> listarBuses() throws RemoteException;

    /** Catalogo de servicios de bus (PREMIER, ECONOMICO, ...) para los formularios. */
    List<Map<String, Object>> listarServicios() throws RemoteException;

    Bus obtenerPorId(int idBus) throws RemoteException;

    boolean insertarBusConAsientos(Bus bus) throws RemoteException;

    boolean actualizar(Bus bus) throws RemoteException;

    boolean eliminarLogico(int idBus) throws RemoteException;
}
