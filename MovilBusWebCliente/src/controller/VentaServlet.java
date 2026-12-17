package controller;

import control.VentaControl;
import control.ViajeControl;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.Usuario;

/**
 * Controlador web de venta de pasajes.
 * La transaccion (cliente, precio, pasaje y pago) se ejecuta en el servidor
 * RMI; este servlet solo valida parametros y redirige.
 */
@WebServlet(name = "VentaServlet", urlPatterns = {"/VentaServlet"})
public class VentaServlet extends HttpServlet {

    private final ViajeControl viajeDAO = new ViajeControl();
    private final VentaControl ventaDAO = new VentaControl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String accion = request.getParameter("accion");
        if (accion == null) accion = "";

        try {
            if (accion.equals("buscar")) {
                int idOrigen = Integer.parseInt(request.getParameter("idOrigen"));
                int idDestino = Integer.parseInt(request.getParameter("idDestino"));
                String fecha = request.getParameter("fecha");

                List<Map<String, Object>> viajes = viajeDAO.buscarViajesParaVenta(idOrigen, idDestino, fecha);
                request.setAttribute("listaViajesBusqueda", viajes);

            } else if (accion.equals("historial")) {
                HttpSession sess = request.getSession(false);
                Usuario userHist = (sess != null) ? (Usuario) sess.getAttribute("usuarioSesion") : null;

                if (userHist == null) {
                    response.sendRedirect("login.jsp");
                    return;
                }

                String rol = userHist.getRol();
                List<Map<String, Object>> historial = new ArrayList<>();

                if ("ADMINISTRADOR".equalsIgnoreCase(rol) || "VENDEDOR".equalsIgnoreCase(rol)) {
                    historial = ventaDAO.listarVentas();
                } else if ("CLIENTE_WEB".equalsIgnoreCase(rol)) {
                    historial = ventaDAO.listarVentasPorCliente(userHist.getUsername());
                }
                request.setAttribute("listaVentas", historial);
                request.setAttribute("esHistorialCliente", "CLIENTE_WEB".equalsIgnoreCase(rol));

            } else if (accion.equals("verAsientos")) {
                int idViaje = Integer.parseInt(request.getParameter("idViaje"));

                int idOrigen = Integer.parseInt(request.getParameter("idOrigen"));
                int idDestino = Integer.parseInt(request.getParameter("idDestino"));
                String fecha = request.getParameter("fecha");
                List<Map<String, Object>> viajes = viajeDAO.buscarViajesParaVenta(idOrigen, idDestino, fecha);
                request.setAttribute("listaViajesBusqueda", viajes);

                int capacidad = viajeDAO.obtenerCapacidadBusPorViaje(idViaje);
                request.setAttribute("capacidadBus", capacidad);

                List<model.Asiento> croquis = viajeDAO.generarCroquisDinamico(idViaje);
                request.setAttribute("listaAsientosIntel", croquis);
            }
        } catch (Exception e) {
            System.err.println("Error en VentaServlet GET: " + e.getMessage());
        }

        HttpSession sess = request.getSession(false);
        Usuario userFwd = (sess != null) ? (Usuario) sess.getAttribute("usuarioSesion") : null;
        boolean esCliente = (userFwd != null && "CLIENTE_WEB".equalsIgnoreCase(userFwd.getRol()));
        boolean esAnonimo = (userFwd == null);

        if ("historial".equals(accion)) {
            boolean esCliHist = request.getAttribute("esHistorialCliente") != null
                    && (boolean) request.getAttribute("esHistorialCliente");
            if (esCliHist) {
                request.getRequestDispatcher("index.jsp").forward(request, response);
            } else {
                request.getRequestDispatcher("historial-ventas.jsp").forward(request, response);
            }
        } else if (esCliente || esAnonimo) {
            request.getRequestDispatcher("index.jsp").forward(request, response);
        } else {
            request.getRequestDispatcher("ventas.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String accion = request.getParameter("accion");

        if ("guardarVenta".equals(accion)) {
            procesarVentaUnica(request, response);
        } else if ("guardarVentaMulti".equals(accion)) {
            procesarVentaMultiple(request, response);
        } else if ("anularPasaje".equals(accion)) {
            procesarAnulacion(request, response);
        }
    }

    private void procesarVentaUnica(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idViajeParam = request.getParameter("idViaje");
        String numAsientoParam = request.getParameter("numAsiento");
        String dni = request.getParameter("dni");
        String nombrePasajero = request.getParameter("nombrePasajero");

        String idOrigen = request.getParameter("idOrigen");
        String idDestino = request.getParameter("idDestino");
        String fecha = request.getParameter("fecha");

        String baseRedirect = "VentaServlet?accion=verAsientos&idViaje=" + idViajeParam
                + "&idOrigen=" + idOrigen + "&idDestino=" + idDestino + "&fecha=" + fecha;

        Integer idVendedor = obtenerIdVendedor(request);

        if (numAsientoParam == null || numAsientoParam.trim().isEmpty() || idViajeParam == null) {
            response.sendRedirect(baseRedirect + "&status=error");
            return;
        }

        try {
            int idViaje = Integer.parseInt(idViajeParam);
            int numAsiento = Integer.parseInt(numAsientoParam);

            int idPasajeGenerado = ventaDAO.emitirPasaje(idViaje, numAsiento, dni, nombrePasajero,
                    idVendedor, request.getParameter("metodoPago"));

            if (idPasajeGenerado > 0) {
                response.sendRedirect("pasaje-confirmado.jsp?idPasaje=" + idPasajeGenerado);
            } else {
                response.sendRedirect(baseRedirect + "&status=error");
            }
        } catch (Exception e) {
            System.err.println("Error en venta unica: " + e.getMessage());
            response.sendRedirect(baseRedirect + "&status=error");
        }
    }

    private void procesarVentaMultiple(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idViajeParam = request.getParameter("idViaje");
        String idOrigen = request.getParameter("idOrigen");
        String idDestino = request.getParameter("idDestino");
        String fecha = request.getParameter("fecha");

        String baseRedirect = "VentaServlet?accion=verAsientos&idViaje=" + idViajeParam
                + "&idOrigen=" + idOrigen + "&idDestino=" + idDestino + "&fecha=" + fecha;

        Integer idVendedor = obtenerIdVendedor(request);

        if (idViajeParam == null || idViajeParam.isEmpty()) {
            response.sendRedirect(baseRedirect + "&status=error");
            return;
        }

        String[] asientos = request.getParameterValues("numAsiento");
        String[] dnis = request.getParameterValues("dni");
        String[] nombres = request.getParameterValues("nombrePasajero");

        if (asientos == null || asientos.length == 0) {
            response.sendRedirect(baseRedirect + "&status=error");
            return;
        }

        try {
            int idViaje = Integer.parseInt(idViajeParam);
            List<Integer> listaAsientos = new ArrayList<>();
            List<String> listaDnis = new ArrayList<>();
            List<String> listaNombres = new ArrayList<>();

            for (int i = 0; i < asientos.length; i++) {
                listaAsientos.add(Integer.parseInt(asientos[i]));
                listaDnis.add((dnis != null && i < dnis.length) ? dnis[i] : "00000000");
                listaNombres.add((nombres != null && i < nombres.length) ? nombres[i] : "-");
            }

            List<Integer> idsGenerados = ventaDAO.emitirPasajes(idViaje, listaAsientos, listaDnis,
                    listaNombres, idVendedor, request.getParameter("metodoPago"));

            if (idsGenerados.isEmpty()) {
                response.sendRedirect(baseRedirect + "&status=error");
                return;
            }

            StringBuilder ids = new StringBuilder();
            for (Integer id : idsGenerados) {
                if (ids.length() > 0) ids.append(",");
                ids.append(id);
            }

            response.sendRedirect("pasaje-confirmado.jsp?idPasaje=" + idsGenerados.get(idsGenerados.size() - 1)
                    + "&multi=" + ids);
        } catch (Exception e) {
            System.err.println("Error en venta multiple: " + e.getMessage());
            response.sendRedirect(baseRedirect + "&status=error");
        }
    }

    private void procesarAnulacion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sess = request.getSession(false);
        Usuario userAnul = (sess != null) ? (Usuario) sess.getAttribute("usuarioSesion") : null;

        if (userAnul == null || (!"ADMINISTRADOR".equalsIgnoreCase(userAnul.getRol())
                && !"VENDEDOR".equalsIgnoreCase(userAnul.getRol()))) {
            response.sendRedirect("login.jsp");
            return;
        }

        String idPasajeStr = request.getParameter("idPasaje");
        if (idPasajeStr == null || idPasajeStr.isEmpty()) {
            response.sendRedirect("VentaServlet?accion=historial&status=error");
            return;
        }

        try {
            int idPasaje = Integer.parseInt(idPasajeStr);
            boolean exito = ventaDAO.anularPasaje(idPasaje);
            response.sendRedirect("VentaServlet?accion=historial&status=" + (exito ? "anulado" : "error"));
        } catch (NumberFormatException e) {
            response.sendRedirect("VentaServlet?accion=historial&status=error");
        }
    }

    private Integer obtenerIdVendedor(HttpServletRequest request) {
        HttpSession sess = request.getSession(false);
        Usuario userVenta = (sess != null) ? (Usuario) sess.getAttribute("usuarioSesion") : null;
        if (userVenta != null && ("ADMINISTRADOR".equalsIgnoreCase(userVenta.getRol())
                || "VENDEDOR".equalsIgnoreCase(userVenta.getRol()))) {
            return userVenta.getIdUsuario();
        }
        return null;
    }
}
