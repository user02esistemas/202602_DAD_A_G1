package control;

import Interface.IBus;
import model.Bus;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public class BusControl extends ControlRMI {

    private IBus servicio() throws RemoteException {
        return buscar("bus", IBus.class);
    }

    public List<Bus> listarBuses() {
        try {
            return servicio().listarBuses();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarServicios() {
        try {
            return servicio().listarServicios();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public Bus obtenerPorId(int idBus) {
        try {
            return servicio().obtenerPorId(idBus);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean insertarBusConAsientos(Bus bus) {
        try {
            return servicio().insertarBusConAsientos(bus);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizar(Bus bus) {
        try {
            return servicio().actualizar(bus);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean eliminarLogico(int idBus) {
        try {
            return servicio().eliminarLogico(idBus);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
