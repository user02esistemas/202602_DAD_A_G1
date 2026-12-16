package Interface;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Servicio remoto de venta de pasajes.
 * El precio lo calcula SIEMPRE el servidor (precio base + tipo de asiento + recargo).
 */
public interface IVenta extends Remote {

    List<Map<String, Object>> listarVentas() throws RemoteException;

    List<Map<String, Object>> listarVentasPorVendedor(int idUsuario) throws RemoteException;

    List<Map<String, Object>> listarVentasPorCliente(String dniCliente) throws RemoteException;

    Map<String, Object> obtenerVentaPorId(int idPasaje) throws RemoteException;

    List<Map<String, Object>> obtenerVentasPorIds(String idsConcatenados) throws RemoteException;

    boolean anularPasaje(int idPasaje) throws RemoteException;

    /**
     * Emite un pasaje para un asiento concreto.
     *
     * @return id del pasaje generado, o 0 si no se pudo emitir.
     */
    int emitirPasaje(int idViaje, int numeroAsiento, String dni, String nombreCompleto,
                     Integer idVendedor, String metodoPago) throws RemoteException;

    /**
     * Emite varios pasajes en una sola transaccion (todo o nada).
     *
     * @return ids de los pasajes generados; lista vacia si fallo la transaccion.
     */
    List<Integer> emitirPasajes(int idViaje, List<Integer> asientos, List<String> dnis,
                                List<String> nombres, Integer idVendedor,
                                String metodoPago) throws RemoteException;
}
