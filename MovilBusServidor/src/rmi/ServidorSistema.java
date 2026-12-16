package rmi;

import Interface.IBus;
import Interface.ICiudad;
import Interface.ICliente;
import Interface.IConductor;
import Interface.ICitaEncomienda;
import Interface.IEncomienda;
import Interface.IRuta;
import Interface.IUsuario;
import Interface.IVenta;
import Interface.IViaje;
import dao.BusDAO;
import dao.CitaEncomiendaDAO;
import dao.CiudadDAO;
import dao.ClienteDAO;
import dao.ConductorDAO;
import dao.EncomiendaDAO;
import dao.RutaDAO;
import dao.UsuarioDAO;
import dao.VentaDAO;
import dao.ViajeDAO;
import java.net.InetAddress;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.CountDownLatch;

/**
 * Arranque del servidor RMI de MovilBus.
 *
 * Publica en el registro los servicios de cada modulo. El registro se guarda
 * en una variable estatica para que el recolector de basura no lo elimine
 * (defecto tipico de los ejemplos con una variable local).
 *
 * Puerto por defecto: 3239. Se puede cambiar con -Dmovilbus.rmi.port=xxxx
 * o con la variable de entorno MOVILBUS_RMI_PORT.
 */
public class ServidorSistema {

    public static final int PUERTO_DEFECTO = 3239;
    private static Registry registro;

    public static void main(String[] args) {
        int puerto = leerPuerto();

        try {
            String host = InetAddress.getLocalHost().getHostAddress();
            System.out.println("=====================================================");
            System.out.println(" MovilBus - Servidor RMI");
            System.out.println(" Host: " + host + "   Puerto: " + puerto);
            System.out.println("=====================================================");

            registro = LocateRegistry.createRegistry(puerto);

            ICiudad ciudad = new CiudadDAO();
            IBus bus = new BusDAO();
            IConductor conductor = new ConductorDAO();
            IRuta ruta = new RutaDAO();
            IUsuario usuario = new UsuarioDAO();
            ICliente cliente = new ClienteDAO();
            IViaje viaje = new ViajeDAO();
            IVenta venta = new VentaDAO();
            IEncomienda encomienda = new EncomiendaDAO();
            ICitaEncomienda cita = new CitaEncomiendaDAO();

            registro.rebind("ciudad", ciudad);
            registro.rebind("bus", bus);
            registro.rebind("conductor", conductor);
            registro.rebind("ruta", ruta);
            registro.rebind("usuario", usuario);
            registro.rebind("cliente", cliente);
            registro.rebind("viaje", viaje);
            registro.rebind("venta", venta);
            registro.rebind("encomienda", encomienda);
            registro.rebind("citaEncomienda", cita);

            System.out.println("Servicios publicados:");
            System.out.println("  ciudad, bus, conductor, ruta, usuario, cliente,");
            System.out.println("  viaje, venta, encomienda, citaEncomienda");
            System.out.println("Servidor listo. Presione Ctrl+C para detenerlo.");

            new CountDownLatch(1).await();

        } catch (Exception e) {
            System.err.println("[MovilBus] No se pudo iniciar el servidor RMI: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static int leerPuerto() {
        String valor = System.getProperty("movilbus.rmi.port");
        if (valor == null || valor.isEmpty()) {
            valor = System.getenv("MOVILBUS_RMI_PORT");
        }
        try {
            return valor == null || valor.isEmpty() ? PUERTO_DEFECTO : Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            return PUERTO_DEFECTO;
        }
    }
}
