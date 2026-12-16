package Interface;

import model.Usuario;
import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Servicio remoto de autenticacion.
 */
public interface IUsuario extends Remote {

    Usuario validarLogin(String username, String password) throws RemoteException;
}
