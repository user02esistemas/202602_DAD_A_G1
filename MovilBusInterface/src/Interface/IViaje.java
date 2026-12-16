package Interface;

import model.Asiento;
import model.Viaje;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Servicio remoto para la programacion y consulta de Viajes.
 */
public interface IViaje extends Remote {

    boolean programarViajeConTripulacion(Viaje viaje, List<Integer> idConductores) throws RemoteException;

    boolean actualizarEstado(int idViaje, String estado) throws RemoteException;

    boolean cancelarViaje(int idViaje) throws RemoteException;

    List<Map<String, Object>> listarViajesProgramados() throws RemoteException;

    List<Map<String, Object>> buscarViajesParaVenta(int idOrigen, int idDestino, String fecha) throws RemoteException;

    Map<String, Object> obtenerInfoViaje(int idViaje) throws RemoteException;

    int obtenerCapacidadBusPorViaje(int idViaje) throws RemoteException;

    List<Integer> obtenerAsientosOcupados(int idViaje) throws RemoteException;

    List<Asiento> generarCroquisDesdeBD(int idViaje) throws RemoteException;

    List<Asiento> generarCroquisDinamico(int idViaje) throws RemoteException;
}
