package control;

import Interface.ICitaEncomienda;
import model.CitaEncomienda;
import java.rmi.RemoteException;
import java.util.List;

public class CitaControl extends ControlRMI {

    private ICitaEncomienda servicio() throws RemoteException {
        return buscar("citaEncomienda", ICitaEncomienda.class);
    }

    public int insertarCita(CitaEncomienda cita, String dniCliente,
                            String nombreCliente, String telefono) {
        try {
            return servicio().insertarCita(cita, dniCliente, nombreCliente, telefono);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<CitaEncomienda> listarCitas() {
        try {
            return servicio().listarCitas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<CitaEncomienda> listarCitasPorCliente(String dniCliente) {
        try {
            return servicio().listarCitasPorCliente(dniCliente);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizarEstado(int idCita, String nuevoEstado) {
        try {
            return servicio().actualizarEstado(idCita, nuevoEstado);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
