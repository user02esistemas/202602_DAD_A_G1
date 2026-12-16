package Interface;

import model.Cliente;
import model.Usuario;
import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Servicio remoto para el registro de clientes web (Cliente + Usuario).
 */
public interface ICliente extends Remote {

    boolean registrarClienteConUsuario(Cliente cliente, Usuario usuario) throws RemoteException;
}
