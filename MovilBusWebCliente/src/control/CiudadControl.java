package control;

import Interface.ICiudad;
import model.Ciudad;
import java.rmi.RemoteException;
import java.util.List;

public class CiudadControl extends ControlRMI {

    private ICiudad servicio() throws RemoteException {
        return buscar("ciudad", ICiudad.class);
    }

    public List<Ciudad> listarTodas() {
        try {
            return servicio().listarTodas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Ciudad> listarActivas() {
        try {
            return servicio().listarActivas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public Ciudad obtenerPorId(int id) {
        try {
            return servicio().obtenerPorId(id);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean insertar(Ciudad ciudad) {
        try {
            return servicio().insertar(ciudad);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean actualizar(Ciudad ciudad) {
        try {
            return servicio().actualizar(ciudad);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean eliminarLogico(int idCiudad) {
        try {
            return servicio().eliminarLogico(idCiudad);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
