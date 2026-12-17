package control;

import Interface.IEncomienda;
import model.Encomienda;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public class EncomiendaControl extends ControlRMI {

    private IEncomienda servicio() throws RemoteException {
        return buscar("encomienda", IEncomienda.class);
    }

    public boolean registrarEncomienda(Encomienda encomienda,
                                       String dniRemitente, String nombreRemitente,
                                       String dniDestinatario, String nombreDestinatario,
                                       Integer idVendedor, String metodoPago) {
        try {
            return servicio().registrarEncomienda(encomienda, dniRemitente, nombreRemitente,
                    dniDestinatario, nombreDestinatario, idVendedor, metodoPago);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarEncomiendas() {
        try {
            return servicio().listarEncomiendas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarEncomiendasPorCliente(String dniCliente) {
        try {
            return servicio().listarEncomiendasPorCliente(dniCliente);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizarEstado(int idEncomienda, String nuevoEstado) {
        try {
            return servicio().actualizarEstado(idEncomienda, nuevoEstado);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
