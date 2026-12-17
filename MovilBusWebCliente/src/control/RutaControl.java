package control;

import Interface.IRuta;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public class RutaControl extends ControlRMI {

    private IRuta servicio() throws RemoteException {
        return buscar("ruta", IRuta.class);
    }

    public double obtenerDuracionRuta(int idRuta) {
        try {
            return servicio().obtenerDuracionRuta(idRuta);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarRutas() {
        try {
            return servicio().listarRutas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarRutasActivas() {
        try {
            return servicio().listarRutasActivas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarCiudades() {
        try {
            return servicio().listarCiudades();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean insertar(int idOrigen, int idDestino, double duracion, double precioBase) {
        try {
            return servicio().insertar(idOrigen, idDestino, duracion, precioBase);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizar(int idRuta, int idOrigen, int idDestino, double duracion,
                              double precioBase, String estado) {
        try {
            return servicio().actualizar(idRuta, idOrigen, idDestino, duracion, precioBase, estado);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean eliminarLogico(int idRuta) {
        try {
            return servicio().eliminarLogico(idRuta);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
