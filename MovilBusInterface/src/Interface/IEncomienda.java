package Interface;

import model.Encomienda;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Servicio remoto para el envio de encomiendas.
 */
public interface IEncomienda extends Remote {

    boolean registrarEncomienda(Encomienda encomienda,
                                String dniRemitente, String nombreRemitente,
                                String dniDestinatario, String nombreDestinatario,
                                Integer idVendedor, String metodoPago) throws RemoteException;

    List<Map<String, Object>> listarEncomiendas() throws RemoteException;

    List<Map<String, Object>> listarEncomiendasPorCliente(String dniCliente) throws RemoteException;

    boolean actualizarEstado(int idEncomienda, String nuevoEstado) throws RemoteException;
}
