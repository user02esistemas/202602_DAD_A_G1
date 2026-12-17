package control;

import Interface.IConductor;
import model.Conductor;
import java.rmi.RemoteException;
import java.util.List;

public class ConductorControl extends ControlRMI {

    private IConductor servicio() throws RemoteException {
        return buscar("conductor", IConductor.class);
    }

    public List<Conductor> listarConductoresDisponibles() {
        try {
            return servicio().listarConductoresDisponibles();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Conductor> listarConductores() {
        try {
            return servicio().listarConductores();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public Conductor obtenerPorId(int id) {
        try {
            return servicio().obtenerPorId(id);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean insertar(Conductor conductor) {
        try {
            return servicio().insertar(conductor);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizar(Conductor conductor) {
        try {
            return servicio().actualizar(conductor);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean eliminarLogico(int idConductor) {
        try {
            return servicio().eliminarLogico(idConductor);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
