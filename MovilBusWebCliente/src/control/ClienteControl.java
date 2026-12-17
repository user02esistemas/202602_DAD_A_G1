package control;

import Interface.ICliente;
import model.Cliente;
import model.Usuario;
import java.rmi.RemoteException;

public class ClienteControl extends ControlRMI {

    private ICliente servicio() throws RemoteException {
        return buscar("cliente", ICliente.class);
    }

    public boolean registrarClienteConUsuario(Cliente cliente, Usuario usuario) {
        try {
            return servicio().registrarClienteConUsuario(cliente, usuario);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
