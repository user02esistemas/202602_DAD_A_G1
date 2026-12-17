package control;

import Interface.IVenta;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public class VentaControl extends ControlRMI {

    private IVenta servicio() throws RemoteException {
        return buscar("venta", IVenta.class);
    }

    public List<Map<String, Object>> listarVentas() {
        try {
            return servicio().listarVentas();
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarVentasPorVendedor(int idUsuario) {
        try {
            return servicio().listarVentasPorVendedor(idUsuario);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> listarVentasPorCliente(String dniCliente) {
        try {
            return servicio().listarVentasPorCliente(dniCliente);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public Map<String, Object> obtenerVentaPorId(int idPasaje) {
        try {
            return servicio().obtenerVentaPorId(idPasaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Map<String, Object>> obtenerVentasPorIds(String ids) {
        try {
            return servicio().obtenerVentasPorIds(ids);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public boolean anularPasaje(int idPasaje) {
        try {
            return servicio().anularPasaje(idPasaje);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public int emitirPasaje(int idViaje, int numeroAsiento, String dni, String nombreCompleto,
                            Integer idVendedor, String metodoPago) {
        try {
            return servicio().emitirPasaje(idViaje, numeroAsiento, dni, nombreCompleto,
                    idVendedor, metodoPago);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }

    public List<Integer> emitirPasajes(int idViaje, List<Integer> asientos, List<String> dnis,
                                       List<String> nombres, Integer idVendedor, String metodoPago) {
        try {
            return servicio().emitirPasajes(idViaje, asientos, dnis, nombres, idVendedor, metodoPago);
        } catch (RemoteException e) {
            throw sinConexion(e);
        }
    }
}
