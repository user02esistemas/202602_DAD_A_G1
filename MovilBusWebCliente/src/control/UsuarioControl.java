package control;

import Interface.IUsuario;
import model.Usuario;
import java.rmi.RemoteException;

public class UsuarioControl extends ControlRMI {

    private IUsuario servicio() throws RemoteException {
        return buscar("usuario", IUsuario.class);
    }

    public Usuario validarLogin(String username, String password) {
        try {
            return servicio().validarLogin(username, password);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
