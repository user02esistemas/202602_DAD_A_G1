package Interface;

import model.CitaEncomienda;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Servicio remoto para las citas de encomienda agendadas por los clientes.
 */
public interface ICitaEncomienda extends Remote {

    int insertarCita(CitaEncomienda cita, String dniCliente,
                     String nombreCliente, String telefono) throws RemoteException;

    List<CitaEncomienda> listarCitas() throws RemoteException;

    List<CitaEncomienda> listarCitasPorCliente(String dniCliente) throws RemoteException;

    boolean actualizarEstado(int idCita, String nuevoEstado) throws RemoteException;
}
