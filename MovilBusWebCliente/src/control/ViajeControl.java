package control;

import Interface.IViaje;
import model.Asiento;
import model.Viaje;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public class ViajeControl extends ControlRMI {

    private IViaje servicio() throws RemoteException {
        return buscar("viaje", IViaje.class);
    }

    public boolean programarViajeConTripulacion(Viaje viaje, List<Integer> idConductores) {
        try {
            return servicio().programarViajeConTripulacion(viaje, idConductores);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean cancelarViaje(int idViaje) {
        try {
            return servicio().cancelarViaje(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizarEstado(int idViaje, String estado) {
        try {
            return servicio().actualizarEstado(idViaje, estado);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarViajesProgramados() {
        try {
            return servicio().listarViajesProgramados();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> buscarViajesParaVenta(int idOrigen, int idDestino, String fecha) {
        try {
            return servicio().buscarViajesParaVenta(idOrigen, idDestino, fecha);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public Map<String, Object> obtenerInfoViaje(int idViaje) {
        try {
            return servicio().obtenerInfoViaje(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public int obtenerCapacidadBusPorViaje(int idViaje) {
        try {
            return servicio().obtenerCapacidadBusPorViaje(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Integer> obtenerAsientosOcupados(int idViaje) {
        try {
            return servicio().obtenerAsientosOcupados(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Asiento> generarCroquisDesdeBD(int idViaje) {
        try {
            return servicio().generarCroquisDesdeBD(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Asiento> generarCroquisDinamico(int idViaje) {
        try {
            return servicio().generarCroquisDinamico(idViaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
