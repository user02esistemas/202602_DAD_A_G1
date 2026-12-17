package api;

import control.BusControl;
import control.CitaControl;
import control.CiudadControl;
import control.ConductorControl;
import control.ControlException;
import control.EncomiendaControl;
import control.RutaControl;
import control.UsuarioControl;
import control.VentaControl;
import control.ViajeControl;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import model.Asiento;
import model.Bus;
import model.CitaEncomienda;
import model.Ciudad;
import model.Conductor;
import model.Encomienda;
import model.Usuario;
import model.Viaje;

/**
 * Puente JSON entre la app movil y los servicios RMI de MovilBus.
 *
 * Android no puede hablar java.rmi, asi que este servlet expone por HTTP los
 * mismos servicios remotos que usa el sitio web (control.*). No consulta la
 * base de datos directamente: todo pasa por el servidor RMI.
 *
 * Autenticacion: POST /api/auth/login devuelve un token firmado (HMAC) que la
 * app envia como "Authorization: Bearer ...". Los endpoints de consulta y los
 * de venta/encomienda aceptan ADMINISTRADOR y VENDEDOR; el mantenimiento de
 * buses, conductores, ciudades, rutas y viajes queda reservado al ADMINISTRADOR.
 */
@WebServlet(name = "ApiMovilServlet", urlPatterns = {"/api/*"})
public class ApiServlet extends HttpServlet {

    private static final Set<String> METODOS_PAGO =
            Set.of("EFECTIVO", "TARJETA", "YAPE", "PLIN", "TRANSFERENCIA");
    private static final Set<String> ESTADOS_VIAJE =
            Set.of("PROGRAMADO", "EN_RUTA", "FINALIZADO", "CANCELADO");
    private static final Set<String> ESTADOS_ENCOMIENDA =
            Set.of("REGISTRADO", "EN VIAJE", "ENTREGADO", "ANULADO");
    private static final Set<String> ESTADOS_CITA =
            Set.of("PENDIENTE", "CONFIRMADA", "CANCELADA", "COMPLETADA");

    private final BusControl buses = new BusControl();
    private final ConductorControl conductores = new ConductorControl();
    private final CiudadControl ciudades = new CiudadControl();
    private final RutaControl rutas = new RutaControl();
    private final ViajeControl viajes = new ViajeControl();
    private final VentaControl ventas = new VentaControl();
    private final EncomiendaControl encomiendas = new EncomiendaControl();
    private final CitaControl citas = new CitaControl();
    private final UsuarioControl usuarios = new UsuarioControl();

    // ------------------------------------------------------------------ HTTP
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        procesar("GET", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        procesar("POST", req, resp);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        procesar("PUT", req, resp);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        procesar("DELETE", req, resp);
    }

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) {
        cors(resp);
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    private void procesar(String metodo, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        cors(resp);
        resp.setCharacterEncoding("UTF-8");

        String path = req.getPathInfo();
        List<String> seg = new ArrayList<>();
        if (path != null) {
            for (String parte : path.split("/")) {
                if (!parte.isEmpty()) {
                    seg.add(parte);
                }
            }
        }

        try {
            if ("POST".equals(metodo) && seg.size() == 2
                    && "auth".equals(seg.get(0)) && "login".equals(seg.get(1))) {
                login(req, resp);
                return;
            }
            if ("GET".equals(metodo) && seg.size() == 1 && "health".equals(seg.get(0))) {
                responder(resp, 200, mapa("estado", "ok", "servicio", "MovilBus RMI API"));
                return;
            }

            Map<String, Object> sesion = sesion(req);

            if ("GET".equals(metodo)) {
                atenderGet(seg, req, resp, sesion);
            } else if ("POST".equals(metodo)) {
                atenderPost(seg, req, resp, sesion);
            } else if ("PUT".equals(metodo)) {
                atenderPut(seg, req, resp, sesion);
            } else if ("DELETE".equals(metodo)) {
                atenderDelete(seg, req, resp, sesion);
            } else {
                throw new ErrorApi(405, "Metodo no permitido.");
            }
        } catch (ErrorApi error) {
            responder(resp, error.codigo, mapa("error", error.getMessage()));
        } catch (ControlException error) {
            responder(resp, 503, mapa("error", error.getMessage()));
        } catch (IllegalArgumentException error) {
            responder(resp, 400, mapa("error", "Datos no validos: " + error.getMessage()));
        } catch (RuntimeException error) {
            log("Error no controlado en /api/" + String.join("/", seg), error);
            responder(resp, 500, mapa("error", "Ocurrio un error inesperado en el servidor."));
        }
    }

    // ------------------------------------------------------------------- GET
    private void atenderGet(List<String> seg, HttpServletRequest req,
                            HttpServletResponse resp, Map<String, Object> sesion) throws IOException {
        String recurso = seg.isEmpty() ? "" : seg.get(0);

        switch (recurso) {
            case "auth":
                if (seg.size() == 2 && "perfil".equals(seg.get(1))) {
                    responder(resp, 200, mapa("usuario", sesion));
                    return;
                }
                break;
            case "servicios": {
                List<Map<String, Object>> lista = new ArrayList<>();
                for (Map<String, Object> item : buses.listarServicios()) {
                    lista.add(mapa(
                            "id_servicio", entero(item.get("idServicio")),
                            "nombre_servicio", item.get("nombreServicio"),
                            "descripcion", item.get("descripcion")));
                }
                responder(resp, 200, mapa("servicios", lista));
                return;
            }
            case "buses": {
                if (seg.size() == 2) {
                    Bus bus = buses.obtenerPorId(numero(seg.get(1)));
                    if (bus == null) {
                        throw new ErrorApi(404, "El bus #" + seg.get(1) + " no existe.");
                    }
                    responder(resp, 200, mapa("bus", jsonBus(bus)));
                    return;
                }
                boolean incluir = bandera(req, "incluir_inactivos");
                List<Object> lista = new ArrayList<>();
                for (Bus bus : buses.listarBuses()) {
                    if (incluir || !"INACTIVO".equalsIgnoreCase(bus.getEstado())) {
                        lista.add(jsonBus(bus));
                    }
                }
                responder(resp, 200, mapa("buses", lista));
                return;
            }
            case "conductores": {
                if (seg.size() == 2) {
                    Conductor conductor = conductores.obtenerPorId(numero(seg.get(1)));
                    if (conductor == null) {
                        throw new ErrorApi(404, "El conductor #" + seg.get(1) + " no existe.");
                    }
                    responder(resp, 200, mapa("conductor", jsonConductor(conductor)));
                    return;
                }
                boolean disponibles = bandera(req, "disponibles");
                List<Conductor> originales = disponibles
                        ? conductores.listarConductoresDisponibles()
                        : conductores.listarConductores();
                List<Object> lista = new ArrayList<>();
                for (Conductor conductor : originales) {
                    lista.add(jsonConductor(conductor));
                }
                responder(resp, 200, mapa("conductores", lista));
                return;
            }
            case "ciudades": {
                if (seg.size() == 2) {
                    Ciudad ciudad = ciudades.obtenerPorId(numero(seg.get(1)));
                    if (ciudad == null) {
                        throw new ErrorApi(404, "La ciudad #" + seg.get(1) + " no existe.");
                    }
                    responder(resp, 200, mapa("ciudad", jsonCiudad(ciudad)));
                    return;
                }
                boolean soloActivas = bandera(req, "solo_activas");
                List<Ciudad> originales = soloActivas
                        ? ciudades.listarActivas()
                        : ciudades.listarTodas();
                List<Object> lista = new ArrayList<>();
                for (Ciudad ciudad : originales) {
                    lista.add(jsonCiudad(ciudad));
                }
                responder(resp, 200, mapa("ciudades", lista));
                return;
            }
            case "rutas": {
                if (seg.size() == 2) {
                    int id = numero(seg.get(1));
                    Map<String, Object> encontrada = null;
                    for (Map<String, Object> ruta : rutas.listarRutas()) {
                        if (entero(ruta.get("idRuta")) == id) {
                            encontrada = ruta;
                            break;
                        }
                    }
                    if (encontrada == null) {
                        throw new ErrorApi(404, "La ruta #" + id + " no existe.");
                    }
                    responder(resp, 200, mapa("ruta", jsonRuta(encontrada)));
                    return;
                }
                boolean soloActivas = bandera(req, "solo_activas");
                List<Map<String, Object>> originales = soloActivas
                        ? rutas.listarRutasActivas()
                        : rutas.listarRutas();
                List<Object> lista = new ArrayList<>();
                for (Map<String, Object> ruta : originales) {
                    lista.add(jsonRuta(ruta));
                }
                responder(resp, 200, mapa("rutas", lista));
                return;
            }
            case "viajes": {
                if (seg.size() == 3 && "asientos".equals(seg.get(2))) {
                    responder(resp, 200, jsonAsientos(numero(seg.get(1))));
                    return;
                }
                List<Object> lista = new ArrayList<>();
                for (Map<String, Object> viaje : viajes.listarViajesProgramados()) {
                    lista.add(jsonViaje(viaje));
                }
                responder(resp, 200, mapa("viajes", lista));
                return;
            }
            case "ventas": {
                if (seg.size() == 2) {
                    Map<String, Object> venta = ventas.obtenerVentaPorId(numero(seg.get(1)));
                    if (venta == null || venta.isEmpty()) {
                        throw new ErrorApi(404, "El pasaje #" + seg.get(1) + " no existe.");
                    }
                    responder(resp, 200, mapa("venta", jsonVenta(venta)));
                    return;
                }
                String estado = textoOpcional(req, "estado");
                String dni = textoOpcional(req, "dni");
                Integer idViaje = enteroOpcional(req, "id_viaje");
                List<Object> lista = new ArrayList<>();
                for (Map<String, Object> venta : ventas.listarVentas()) {
                    if (estado != null && !estado.equalsIgnoreCase(String.valueOf(venta.get("estadoPasaje")))) {
                        continue;
                    }
                    if (dni != null && !dni.equals(String.valueOf(venta.get("dniCliente")))) {
                        continue;
                    }
                    if (idViaje != null && idViaje != entero(venta.get("idViaje"))) {
                        continue;
                    }
                    lista.add(jsonVenta(venta));
                }
                responder(resp, 200, mapa("ventas", lista));
                return;
            }
            case "encomiendas": {
                if (seg.size() == 2) {
                    int id = numero(seg.get(1));
                    Map<String, Object> encontrada = null;
                    for (Map<String, Object> enc : encomiendas.listarEncomiendas()) {
                        if (entero(enc.get("idEncomienda")) == id) {
                            encontrada = enc;
                            break;
                        }
                    }
                    if (encontrada == null) {
                        throw new ErrorApi(404, "La encomienda #" + id + " no existe.");
                    }
                    responder(resp, 200, mapa("encomienda", jsonEncomienda(encontrada)));
                    return;
                }
                String estado = textoOpcional(req, "estado");
                String dni = textoOpcional(req, "dni");
                Integer idViaje = enteroOpcional(req, "id_viaje");
                List<Object> lista = new ArrayList<>();
                for (Map<String, Object> enc : encomiendas.listarEncomiendas()) {
                    if (estado != null && !estado.equalsIgnoreCase(String.valueOf(enc.get("estado")))) {
                        continue;
                    }
                    if (dni != null
                            && !dni.equals(String.valueOf(enc.get("dniRemitente")))
                            && !dni.equals(String.valueOf(enc.get("dniDestinatario")))) {
                        continue;
                    }
                    if (idViaje != null && idViaje != entero(enc.get("idViaje"))) {
                        continue;
                    }
                    lista.add(jsonEncomienda(enc));
                }
                responder(resp, 200, mapa("encomiendas", lista));
                return;
            }
            case "citas": {
                String estado = textoOpcional(req, "estado");
                String dni = textoOpcional(req, "dni");
                List<Object> lista = new ArrayList<>();
                for (CitaEncomienda cita : citas.listarCitas()) {
                    if (estado != null && !estado.equalsIgnoreCase(cita.getEstado())) {
                        continue;
                    }
                    if (dni != null && !dni.equals(cita.getDniCliente())) {
                        continue;
                    }
                    lista.add(jsonCita(cita));
                }
                responder(resp, 200, mapa("citas", lista));
                return;
            }
            case "reportes":
                if (seg.size() == 2 && "dia".equals(seg.get(1))) {
                    responder(resp, 200, jsonReporte(textoOpcional(req, "fecha")));
                    return;
                }
                break;
            default:
                break;
        }
        throw new ErrorApi(404, "Recurso no encontrado: /" + String.join("/", seg));
    }

    // ------------------------------------------------------------------ POST
    private void atenderPost(List<String> seg, HttpServletRequest req,
                             HttpServletResponse resp, Map<String, Object> sesion) throws IOException {
        Map<String, Object> datos = cuerpo(req);
        String recurso = seg.isEmpty() ? "" : seg.get(0);

        switch (recurso) {
            case "buses": {
                soloAdministrador(sesion);
                String placa = texto(datos, "placa", 15).toUpperCase();
                String marca = texto(datos, "marca", 50);
                String modelo = texto(datos, "modelo", 50);
                int capacidad = entero(datos, "capacidad_asientos", 1, 80);
                int pisos = entero(datos, "cantidad_pisos", 1, 2);
                int idServicio = entero(datos, "id_servicio", 1, null);

                boolean creado = buses.insertarBusConAsientos(
                        new Bus(placa, marca, modelo, capacidad, pisos, "ACTIVO", idServicio));
                if (!creado) {
                    throw new ErrorApi(409, "La placa " + placa
                            + " ya esta registrada o no se pudo generar la matriz de asientos.");
                }
                Bus guardado = buscarBus(placa);
                responder(resp, 201, mapa(
                        "mensaje", "Bus registrado y asientos generados.",
                        "bus", guardado == null ? null : jsonBus(guardado)));
                return;
            }
            case "conductores": {
                soloAdministrador(sesion);
                String dni = dniValido(datos, "dni");
                Conductor conductor = new Conductor(0, dni,
                        texto(datos, "nombre", 100), texto(datos, "apellido", 100),
                        texto(datos, "nro_licencia", 30),
                        estado(datos, Set.of("DISPONIBLE", "ASIGNADO", "INACTIVO"), "DISPONIBLE"));
                if (!conductores.insertar(conductor)) {
                    throw new ErrorApi(409, "El DNI " + dni + " ya esta registrado.");
                }
                Conductor guardado = buscarConductor(dni);
                responder(resp, 201, mapa(
                        "mensaje", "Conductor registrado.",
                        "conductor", guardado == null ? null : jsonConductor(guardado)));
                return;
            }
            case "ciudades": {
                soloAdministrador(sesion);
                Ciudad ciudad = new Ciudad(
                        texto(datos, "nombre", 100), texto(datos, "departamento", 100),
                        estado(datos, Set.of("ACTIVO", "INACTIVO"), "ACTIVO"));
                if (!ciudades.insertar(ciudad)) {
                    throw new ErrorApi(409, "No se pudo registrar la ciudad.");
                }
                responder(resp, 201, mapa(
                        "mensaje", "Ciudad registrada.",
                        "ciudad", jsonCiudad(buscarCiudad(ciudad.getNombre()))));
                return;
            }
            case "rutas": {
                soloAdministrador(sesion);
                int idOrigen = entero(datos, "id_origen", 1, null);
                int idDestino = entero(datos, "id_destino", 1, null);
                double duracion = decimal(datos, "duracion_horas", 0.1);
                double precio = decimal(datos, "precio_base", 0.0);
                if (idOrigen == idDestino) {
                    throw new ErrorApi(400, "El origen y el destino deben ser ciudades distintas.");
                }
                if (!rutas.insertar(idOrigen, idDestino, duracion, precio)) {
                    throw new ErrorApi(409, "No se pudo registrar la ruta.");
                }
                responder(resp, 201, mapa("mensaje", "Ruta registrada."));
                return;
            }
            case "viajes": {
                if (seg.size() == 3 && "cancelar".equals(seg.get(2))) {
                    soloAdministrador(sesion);
                    int idViaje = numero(seg.get(1));
                    if (!viajes.cancelarViaje(idViaje)) {
                        throw new ErrorApi(409, "No se pudo cancelar el viaje #" + idViaje + ".");
                    }
                    responder(resp, 200, mapa("mensaje",
                            "Viaje cancelado y tripulacion liberada."));
                    return;
                }
                if (seg.size() != 1) {
                    break;
                }
                soloAdministrador(sesion);
                int idRuta = entero(datos, "id_ruta", 1, null);
                int idBus = entero(datos, "id_bus", 1, null);
                Timestamp salida = fecha(datos, "fecha_hora_salida");
                List<Integer> tripulantes = listaEnteros(datos, "conductores");
                if (tripulantes.isEmpty()) {
                    throw new ErrorApi(400, "Debes asignar al menos un conductor al viaje.");
                }

                double horas = rutas.obtenerDuracionRuta(idRuta);
                Timestamp llegada = new Timestamp(
                        salida.getTime() + Math.max(1L, Math.round(horas * 3600_000d)));

                boolean creado = viajes.programarViajeConTripulacion(
                        new Viaje(idRuta, idBus, salida, llegada, "PROGRAMADO"), tripulantes);
                if (!creado) {
                    throw new ErrorApi(409, "No se pudo programar el viaje con su tripulacion.");
                }
                responder(resp, 201, mapa("mensaje", "Viaje programado con su tripulacion."));
                return;
            }
            case "ventas": {
                if (seg.size() == 3 && "anular".equals(seg.get(2))) {
                    int idPasaje = numero(seg.get(1));
                    if (!ventas.anularPasaje(idPasaje)) {
                        throw new ErrorApi(409, "El pasaje #" + idPasaje
                                + " no existe o ya estaba anulado.");
                    }
                    responder(resp, 200, mapa("mensaje", "Pasaje anulado."));
                    return;
                }
                if (seg.size() != 1) {
                    break;
                }
                int idViaje = entero(datos, "id_viaje", 1, null);
                String metodo = metodoPago(datos);
                List<Map<String, Object>> pasajeros = pasajeros(datos);

                List<Integer> asientos = new ArrayList<>();
                List<String> dnis = new ArrayList<>();
                List<String> nombres = new ArrayList<>();
                for (Map<String, Object> pasajero : pasajeros) {
                    asientos.add(entero(pasajero, "numero_asiento", 1, 80));
                    dnis.add(dniValido(pasajero, "dni"));
                    nombres.add(texto(pasajero, "nombre", 100) + " "
                            + texto(pasajero, "apellido", 100));
                }
                Integer idVendedor = entero(sesion.get("id_usuario"));

                List<Integer> ids = ventas.emitirPasajes(
                        idViaje, asientos, dnis, nombres, idVendedor, metodo);
                if (ids == null || ids.isEmpty()) {
                    throw new ErrorApi(409,
                            "No se pudo emitir el pasaje: el asiento ya fue vendido o el viaje no admite ventas.");
                }

                List<Object> emitidas = new ArrayList<>();
                for (Integer id : ids) {
                    Map<String, Object> venta = ventas.obtenerVentaPorId(id);
                    if (venta != null && !venta.isEmpty()) {
                        emitidas.add(jsonVenta(venta));
                    }
                }
                responder(resp, 201, mapa(
                        "mensaje", ids.size() + " pasaje(s) emitido(s) correctamente.",
                        "ventas", emitidas));
                return;
            }
            case "encomiendas": {
                if (seg.size() != 1) {
                    break;
                }
                int idViaje = entero(datos, "id_viaje", 1, null);
                String descripcion = texto(datos, "descripcion", 255);
                double peso = decimal(datos, "peso_kg", 0.1);
                double precio = decimal(datos, "precio_envio", 0.0);
                String metodo = metodoPago(datos);
                Map<String, Object> remitente = persona(datos, "remitente");
                Map<String, Object> destinatario = persona(datos, "destinatario");

                Encomienda encomienda = new Encomienda(descripcion, peso, precio, idViaje, 0, 0);
                boolean creada = encomiendas.registrarEncomienda(
                        encomienda,
                        String.valueOf(remitente.get("dni")),
                        remitente.get("nombre") + " " + remitente.get("apellido"),
                        String.valueOf(destinatario.get("dni")),
                        destinatario.get("nombre") + " " + destinatario.get("apellido"),
                        entero(sesion.get("id_usuario")), metodo);
                if (!creada) {
                    throw new ErrorApi(409, "No se pudo registrar la encomienda.");
                }
                responder(resp, 201, mapa("mensaje", "Encomienda registrada."));
                return;
            }
            default:
                break;
        }
        throw new ErrorApi(404, "Recurso no encontrado: /" + String.join("/", seg));
    }

    // ------------------------------------------------------------------- PUT
    private void atenderPut(List<String> seg, HttpServletRequest req,
                            HttpServletResponse resp, Map<String, Object> sesion) throws IOException {
        Map<String, Object> datos = cuerpo(req);
        String recurso = seg.isEmpty() ? "" : seg.get(0);

        switch (recurso) {
            case "buses": {
                if (seg.size() != 2) {
                    break;
                }
                soloAdministrador(sesion);
                int id = numero(seg.get(1));
                Bus actual = buses.obtenerPorId(id);
                if (actual == null) {
                    throw new ErrorApi(404, "El bus #" + id + " no existe.");
                }
                Bus bus = new Bus(id, texto(datos, "placa", 15).toUpperCase(),
                        texto(datos, "marca", 50), texto(datos, "modelo", 50),
                        actual.getCapacidadAsientos(), actual.getCantidadPisos(),
                        estado(datos, Set.of("ACTIVO", "MANTENIMIENTO", "INACTIVO"), "ACTIVO"),
                        actual.getIdServicio(), actual.getNombreServicio());
                if (!buses.actualizar(bus)) {
                    throw new ErrorApi(409, "No se pudo actualizar el bus (verifique la placa).");
                }
                responder(resp, 200, mapa("mensaje", "Bus actualizado.",
                        "bus", jsonBus(bus)));
                return;
            }
            case "conductores": {
                if (seg.size() != 2) {
                    break;
                }
                soloAdministrador(sesion);
                int id = numero(seg.get(1));
                if (conductores.obtenerPorId(id) == null) {
                    throw new ErrorApi(404, "El conductor #" + id + " no existe.");
                }
                Conductor conductor = new Conductor(id, dniValido(datos, "dni"),
                        texto(datos, "nombre", 100), texto(datos, "apellido", 100),
                        texto(datos, "nro_licencia", 30),
                        estado(datos, Set.of("DISPONIBLE", "ASIGNADO", "INACTIVO"), "DISPONIBLE"));
                if (!conductores.actualizar(conductor)) {
                    throw new ErrorApi(409, "No se pudo actualizar el conductor.");
                }
                responder(resp, 200, mapa("mensaje", "Conductor actualizado.",
                        "conductor", jsonConductor(conductor)));
                return;
            }
            case "ciudades": {
                if (seg.size() != 2) {
                    break;
                }
                soloAdministrador(sesion);
                int id = numero(seg.get(1));
                if (ciudades.obtenerPorId(id) == null) {
                    throw new ErrorApi(404, "La ciudad #" + id + " no existe.");
                }
                Ciudad ciudad = new Ciudad(id, texto(datos, "nombre", 100),
                        texto(datos, "departamento", 100),
                        estado(datos, Set.of("ACTIVO", "INACTIVO"), "ACTIVO"));
                if (!ciudades.actualizar(ciudad)) {
                    throw new ErrorApi(409, "No se pudo actualizar la ciudad.");
                }
                responder(resp, 200, mapa("mensaje", "Ciudad actualizada.",
                        "ciudad", jsonCiudad(ciudad)));
                return;
            }
            case "rutas": {
                if (seg.size() != 2) {
                    break;
                }
                soloAdministrador(sesion);
                int id = numero(seg.get(1));
                int idOrigen = entero(datos, "id_origen", 1, null);
                int idDestino = entero(datos, "id_destino", 1, null);
                if (idOrigen == idDestino) {
                    throw new ErrorApi(400, "El origen y el destino deben ser ciudades distintas.");
                }
                if (!rutas.actualizar(id, idOrigen, idDestino,
                        decimal(datos, "duracion_horas", 0.1),
                        decimal(datos, "precio_base", 0.0),
                        estado(datos, Set.of("ACTIVO", "INACTIVO"), "ACTIVO"))) {
                    throw new ErrorApi(409, "No se pudo actualizar la ruta #" + id + ".");
                }
                responder(resp, 200, mapa("mensaje", "Ruta actualizada."));
                return;
            }
            case "viajes": {
                if (seg.size() == 3 && "estado".equals(seg.get(2))) {
                    soloAdministrador(sesion);
                    int id = numero(seg.get(1));
                    if (!viajes.actualizarEstado(id,
                            estado(datos, ESTADOS_VIAJE, "PROGRAMADO"))) {
                        throw new ErrorApi(409, "No se pudo actualizar el viaje #" + id + ".");
                    }
                    responder(resp, 200, mapa("mensaje", "Estado del viaje actualizado."));
                    return;
                }
                break;
            }
            case "encomiendas": {
                if (seg.size() == 3 && "estado".equals(seg.get(2))) {
                    int id = numero(seg.get(1));
                    if (!encomiendas.actualizarEstado(id,
                            estado(datos, ESTADOS_ENCOMIENDA, "REGISTRADO"))) {
                        throw new ErrorApi(409, "No se pudo actualizar la encomienda #" + id + ".");
                    }
                    responder(resp, 200, mapa("mensaje", "Estado de la encomienda actualizado."));
                    return;
                }
                break;
            }
            case "citas": {
                if (seg.size() == 3 && "estado".equals(seg.get(2))) {
                    int id = numero(seg.get(1));
                    if (!citas.actualizarEstado(id, estado(datos, ESTADOS_CITA, "PENDIENTE"))) {
                        throw new ErrorApi(409, "No se pudo actualizar la cita #" + id + ".");
                    }
                    responder(resp, 200, mapa("mensaje", "Estado de la cita actualizado."));
                    return;
                }
                break;
            }
            default:
                break;
        }
        throw new ErrorApi(404, "Recurso no encontrado: /" + String.join("/", seg));
    }

    // ---------------------------------------------------------------- DELETE
    private void atenderDelete(List<String> seg, HttpServletRequest req,
                               HttpServletResponse resp, Map<String, Object> sesion) throws IOException {
        if (seg.size() != 2) {
            throw new ErrorApi(404, "Recurso no encontrado: /" + String.join("/", seg));
        }
        soloAdministrador(sesion);
        int id = numero(seg.get(1));
        String recurso = seg.get(0);
        boolean hecho;

        switch (recurso) {
            case "buses":
                hecho = buses.eliminarLogico(id);
                break;
            case "conductores":
                hecho = conductores.eliminarLogico(id);
                break;
            case "ciudades":
                hecho = ciudades.eliminarLogico(id);
                break;
            case "rutas":
                hecho = rutas.eliminarLogico(id);
                break;
            default:
                throw new ErrorApi(404, "Recurso no encontrado: /" + String.join("/", seg));
        }

        if (!hecho) {
            throw new ErrorApi(409, "No se pudo dar de baja el registro #" + id + ".");
        }
        responder(resp, 200, mapa("mensaje", "Registro dado de baja."));
    }

    // ----------------------------------------------------------------- login
    private void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> datos = cuerpo(req);
        String username = texto(datos, "username", 50);
        String password = texto(datos, "password", 255);

        Usuario usuario = usuarios.validarLogin(username, password);
        if (usuario == null) {
            throw new ErrorApi(401, "Usuario o contrasena incorrectos, o cuenta inactiva.");
        }
        if (!"ADMINISTRADOR".equalsIgnoreCase(usuario.getRol())
                && !"VENDEDOR".equalsIgnoreCase(usuario.getRol())) {
            throw new ErrorApi(403, "Esta aplicacion es solo para administradores y vendedores.");
        }

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_usuario", usuario.getIdUsuario());
        json.put("username", usuario.getUsername());
        json.put("nombre", usuario.getNombre());
        json.put("apellido", usuario.getApellido());
        json.put("rol", usuario.getRol());
        json.put("estado", usuario.getEstado());

        responder(resp, 200, mapa("token", TokenApi.crear(json), "usuario", json));
    }

    // -------------------------------------------------------------- seguridad
    private Map<String, Object> sesion(HttpServletRequest req) throws ErrorApi {
        String cabecera = req.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            throw new ErrorApi(401, "Falta el token de sesion.");
        }
        Map<String, Object> payload = TokenApi.verificar(cabecera.substring(7).trim());
        if (payload == null) {
            throw new ErrorApi(401, "Tu sesion expiro o el token no es valido. Vuelve a iniciar sesion.");
        }
        return payload;
    }

    private void soloAdministrador(Map<String, Object> sesion) throws ErrorApi {
        if (!"ADMINISTRADOR".equalsIgnoreCase(String.valueOf(sesion.get("rol")))) {
            throw new ErrorApi(403, "Tu rol no tiene permisos para esta accion.");
        }
    }

    // ------------------------------------------------------------- respuestas
    private void responder(HttpServletResponse resp, int codigo, Object cuerpo) throws IOException {
        resp.setStatus(codigo);
        resp.setContentType("application/json; charset=UTF-8");
        try (PrintWriter salida = resp.getWriter()) {
            salida.print(Json.escribir(cuerpo));
        }
    }

    private void cors(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
    }

    // ------------------------------------------------------- cuerpos / datos
    private Map<String, Object> cuerpo(HttpServletRequest req) throws IOException {
        StringBuilder texto = new StringBuilder();
        try (BufferedReader lector = req.getReader()) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                texto.append(linea);
            }
        }
        Map<String, Object> datos = Json.leerObjeto(texto.toString());
        if (datos == null) {
            throw new ErrorApi(400, "El cuerpo de la peticion debe ser un objeto JSON.");
        }
        return datos;
    }

    private List<Map<String, Object>> pasajeros(Map<String, Object> datos) throws ErrorApi {
        Object valor = datos.get("pasajeros");
        if (!(valor instanceof List) || ((List<?>) valor).isEmpty()) {
            throw new ErrorApi(400, "Debes enviar al menos un pasajero en la venta.");
        }
        List<?> originales = (List<?>) valor;
        if (originales.size() > 40) {
            throw new ErrorApi(400, "No puedes emitir mas de 40 pasajes en una sola venta.");
        }
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object item : originales) {
            if (!(item instanceof Map)) {
                throw new ErrorApi(400, "Cada pasajero debe ser un objeto JSON.");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> pasajero = (Map<String, Object>) item;
            lista.add(pasajero);
        }
        return lista;
    }

    private Map<String, Object> persona(Map<String, Object> datos, String clave) throws ErrorApi {
        Object valor = datos.get(clave);
        if (!(valor instanceof Map)) {
            throw new ErrorApi(400, "Falta el bloque '" + clave + "' con el DNI y el nombre.");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> persona = (Map<String, Object>) valor;
        String dni = dniValido(persona, "dni");
        Map<String, Object> limpia = new LinkedHashMap<>();
        limpia.put("dni", dni);
        limpia.put("nombre", texto(persona, "nombre", 100));
        limpia.put("apellido", texto(persona, "apellido", 100));
        return limpia;
    }

    private String metodoPago(Map<String, Object> datos) throws ErrorApi {
        String metodo = String.valueOf(datos.getOrDefault("metodo_pago", "EFECTIVO")).trim().toUpperCase();
        if (!METODOS_PAGO.contains(metodo)) {
            throw new ErrorApi(400, "El metodo de pago debe ser uno de: "
                    + String.join(", ", METODOS_PAGO) + ".");
        }
        return metodo;
    }

    private String dniValido(Map<String, Object> datos, String campo) throws ErrorApi {
        String dni = texto(datos, campo, 8);
        if (!dni.matches("\\d{8}")) {
            throw new ErrorApi(400, "El DNI debe tener exactamente 8 digitos.");
        }
        return dni;
    }

    private List<Integer> listaEnteros(Map<String, Object> datos, String campo) throws ErrorApi {
        Object valor = datos.get(campo);
        if (!(valor instanceof List)) {
            throw new ErrorApi(400, "Debes enviar la lista '" + campo + "'.");
        }
        List<Integer> lista = new ArrayList<>();
        for (Object item : (List<?>) valor) {
            if (!(item instanceof Number)) {
                throw new ErrorApi(400, "Los IDs de '" + campo + "' deben ser numeros enteros.");
            }
            lista.add(((Number) item).intValue());
        }
        return lista;
    }

    private String texto(Map<String, Object> datos, String campo, int maxima) throws ErrorApi {
        Object valor = datos.get(campo);
        if (valor == null || String.valueOf(valor).trim().isEmpty()) {
            throw new ErrorApi(400, "El campo '" + campo + "' es obligatorio.");
        }
        String limpio = String.valueOf(valor).trim();
        if (limpio.length() > maxima) {
            throw new ErrorApi(400, "El campo '" + campo + "' no puede superar " + maxima + " caracteres.");
        }
        return limpio;
    }

    private int entero(Map<String, Object> datos, String campo, Integer minimo, Integer maximo)
            throws ErrorApi {
        Object valor = datos.get(campo);
        if (!(valor instanceof Number)) {
            throw new ErrorApi(400, "El campo '" + campo + "' debe ser un numero entero.");
        }
        int numero = ((Number) valor).intValue();
        if ((minimo != null && numero < minimo) || (maximo != null && numero > maximo)) {
            throw new ErrorApi(400, "El campo '" + campo + "' esta fuera de rango.");
        }
        return numero;
    }

    private double decimal(Map<String, Object> datos, String campo, double minimo) throws ErrorApi {
        Object valor = datos.get(campo);
        if (!(valor instanceof Number)) {
            throw new ErrorApi(400, "El campo '" + campo + "' debe ser un numero.");
        }
        double numero = ((Number) valor).doubleValue();
        if (numero < minimo) {
            throw new ErrorApi(400, "El campo '" + campo + "' debe ser mayor o igual a " + minimo + ".");
        }
        return numero;
    }

    private String estado(Map<String, Object> datos, Set<String> permitidos, String defecto)
            throws ErrorApi {
        String valor = String.valueOf(datos.getOrDefault("estado", defecto)).trim().toUpperCase();
        if (!permitidos.contains(valor)) {
            throw new ErrorApi(400, "El estado debe ser uno de: " + String.join(", ", permitidos) + ".");
        }
        return valor;
    }

    private Timestamp fecha(Map<String, Object> datos, String campo) throws ErrorApi {
        String crudo = texto(datos, campo, 25).replace('T', ' ').trim();
        for (String patron : new String[]{"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm"}) {
            try {
                LocalDateTime momento = LocalDateTime.parse(crudo,
                        DateTimeFormatter.ofPattern(patron));
                return Timestamp.valueOf(momento);
            } catch (DateTimeParseException ignorado) {
                // Se prueba el siguiente formato.
            }
        }
        throw new ErrorApi(400, "La fecha y hora de salida no tiene un formato valido.");
    }

    private String textoOpcional(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return (valor == null || valor.trim().isEmpty()) ? null : valor.trim();
    }

    private Integer enteroOpcional(HttpServletRequest req, String nombre) throws ErrorApi {
        String valor = textoOpcional(req, nombre);
        if (valor == null) {
            return null;
        }
        try {
            return Integer.valueOf(valor);
        } catch (NumberFormatException error) {
            throw new ErrorApi(400, "El parametro '" + nombre + "' debe ser un numero entero.");
        }
    }

    private boolean bandera(HttpServletRequest req, String nombre) {
        String valor = textoOpcional(req, nombre);
        return valor != null && Arrays.asList("1", "true", "si").contains(valor.toLowerCase());
    }

    private int numero(String texto) throws ErrorApi {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException error) {
            throw new ErrorApi(400, "El identificador '" + texto + "' no es un numero.");
        }
    }

    // ------------------------------------------------------- mapa a JSON API
    private Map<String, Object> mapa(Object... pares) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2) {
            mapa.put(String.valueOf(pares[i]), pares[i + 1]);
        }
        return mapa;
    }

    private Map<String, Object> jsonBus(Bus bus) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_bus", bus.getIdBus());
        json.put("placa", bus.getPlaca());
        json.put("marca", bus.getMarca());
        json.put("modelo", bus.getModelo());
        json.put("capacidad_asientos", bus.getCapacidadAsientos());
        json.put("cantidad_pisos", bus.getCantidadPisos());
        json.put("estado", bus.getEstado());
        json.put("id_servicio", bus.getIdServicio());
        json.put("nombre_servicio", bus.getNombreServicio());
        json.put("asientos_generados", null);
        return json;
    }

    private Map<String, Object> jsonConductor(Conductor conductor) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_conductor", conductor.getIdConductor());
        json.put("dni", conductor.getDni());
        json.put("nombre", conductor.getNombre());
        json.put("apellido", conductor.getApellido());
        json.put("nro_licencia", conductor.getNroLicencia());
        json.put("estado", conductor.getEstado());
        return json;
    }

    private Map<String, Object> jsonCiudad(Ciudad ciudad) {
        if (ciudad == null) {
            return null;
        }
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_ciudad", ciudad.getIdCiudad());
        json.put("nombre", ciudad.getNombre());
        json.put("departamento", ciudad.getDepartamento());
        json.put("estado", ciudad.getEstado());
        return json;
    }

    private Map<String, Object> jsonRuta(Map<String, Object> ruta) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_ruta", entero(ruta.get("idRuta")));
        json.put("id_origen", entero(ruta.get("idOrigen")));
        json.put("id_destino", entero(ruta.get("idDestino")));
        json.put("origen", ruta.get("origen"));
        json.put("destino", ruta.get("destino"));
        json.put("duracion_horas", decimal(ruta.get("duracionHoras")));
        json.put("precio_base", decimal(ruta.get("precioBase")));
        json.put("estado", ruta.get("estado"));
        return json;
    }

    private Map<String, Object> jsonViaje(Map<String, Object> viaje) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_viaje", entero(viaje.get("idViaje")));
        json.put("id_ruta", entero(viaje.get("idRuta")));
        json.put("id_bus", entero(viaje.get("idBus")));
        json.put("nombre_ruta", viaje.get("nombreRuta"));
        json.put("origen", viaje.get("origen"));
        json.put("destino", viaje.get("destino"));
        json.put("placa", viaje.get("placaBus"));
        json.put("marca", viaje.get("marca"));
        json.put("modelo", viaje.get("modelo"));
        json.put("fecha_hora_salida", iso(viaje.get("fechaHora")));
        json.put("fecha_hora_llegada_estimada", iso(viaje.get("fechaHoraLlegada")));
        json.put("estado", viaje.get("estado"));

        List<Object> tripulacion = new ArrayList<>();
        Object crudo = viaje.get("tripulacion");
        if (crudo instanceof List) {
            for (Object item : (List<?>) crudo) {
                if (item instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> conductor = (Map<String, Object>) item;
                    tripulacion.add(mapa(
                            "rol", conductor.get("rol"),
                            "nombre", conductor.get("nombre"),
                            "apellido", conductor.get("apellido")));
                }
            }
        }
        json.put("tripulacion", tripulacion);
        return json;
    }

    private Map<String, Object> jsonAsientos(int idViaje) throws ErrorApi {
        List<Object> lista = new ArrayList<>();
        int disponibles = 0;
        for (Asiento asiento : viajes.generarCroquisDesdeBD(idViaje)) {
            if (!asiento.isEstadoOcupado()) {
                disponibles++;
            }
            lista.add(mapa(
                    "id_bus_asiento", asiento.getIdBusAsiento(),
                    "numero_asiento", asiento.getNumeroAsiento(),
                    "piso", asiento.getPiso(),
                    "fila", asiento.getFila(),
                    "columna", asiento.getColumna(),
                    "posicion", asiento.getPosicion(),
                    "tipo_asiento", asiento.getTipoAsiento(),
                    "precio", redondear(asiento.getPrecio()),
                    "ocupado", asiento.isEstadoOcupado()));
        }
        if (lista.isEmpty()) {
            throw new ErrorApi(404, "El viaje #" + idViaje + " no tiene asientos configurados.");
        }
        Map<String, Object> viaje = new LinkedHashMap<>();
        viaje.put("id_viaje", idViaje);
        return mapa("viaje", viaje, "asientos", lista, "disponibles", disponibles);
    }

    private Map<String, Object> jsonVenta(Map<String, Object> venta) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_pasaje", entero(venta.get("idPasaje")));
        json.put("id_viaje", entero(venta.get("idViaje")));
        json.put("precio_pagado", redondear(decimal(venta.get("precioPagado"))));
        json.put("estado", venta.get("estadoPasaje"));
        json.put("fecha_emision", iso(venta.get("fechaEmision")));

        json.put("cliente", mapa(
                "dni", venta.get("dniCliente"),
                "nombre", venta.get("nombreCliente"),
                "apellido", venta.get("apellidoCliente")));
        json.put("viaje", mapa(
                "origen", venta.get("origen"),
                "destino", venta.get("destino"),
                "placa", venta.get("placa"),
                "marca", venta.get("marca"),
                "modelo", venta.get("modelo"),
                "nombre_servicio", venta.get("nombreServicio"),
                "fecha_hora_salida", iso(venta.get("fechaHoraSalida")),
                "fecha_hora_llegada_estimada", iso(venta.get("fechaHoraLlegada"))));
        json.put("asiento", mapa(
                "numero_asiento", entero(venta.get("numeroAsiento")),
                "piso", entero(venta.get("piso")),
                "tipo_asiento", venta.get("tipoAsiento")));
        json.put("pago", mapa(
                "metodo_pago", venta.get("metodoPago"),
                "vendedor", venta.get("vendedor"),
                "monto_total", redondear(decimal(venta.get("montoTotal")))));
        return json;
    }

    private Map<String, Object> jsonEncomienda(Map<String, Object> enc) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_encomienda", entero(enc.get("idEncomienda")));
        json.put("descripcion", enc.get("descripcion"));
        json.put("peso_kg", redondear(decimal(enc.get("pesoKg"))));
        json.put("precio_envio", redondear(decimal(enc.get("precioEnvio"))));
        json.put("estado", enc.get("estado"));
        json.put("fecha_envio", iso(enc.get("fechaEnvio")));
        json.put("fecha_entrega_real", iso(enc.get("fechaEntrega")));
        json.put("viaje", mapa(
                "id_viaje", entero(enc.get("idViaje")),
                "fecha_hora_salida", iso(enc.get("fechaSalida")),
                "origen", enc.get("origen"),
                "destino", enc.get("destino"),
                "placa", enc.get("placa")));
        json.put("remitente", mapa(
                "dni", enc.get("dniRemitente"),
                "nombre_completo", enc.get("nombreRemitente")));
        json.put("destinatario", mapa(
                "dni", enc.get("dniDestinatario"),
                "nombre_completo", enc.get("nombreDestinatario")));
        json.put("pago", mapa(
                "metodo_pago", enc.get("metodoPago"),
                "vendedor", enc.get("vendedor"),
                "monto_total", redondear(decimal(enc.get("montoPago")))));
        return json;
    }

    private Map<String, Object> jsonCita(CitaEncomienda cita) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id_cita", cita.getIdCita());
        json.put("descripcion", cita.getDescripcion());
        json.put("peso_estimado", redondear(cita.getPesoEstimado()));
        json.put("fecha_preferida", cita.getFechaPreferida());
        json.put("hora_preferida", cita.getHoraPreferida());
        json.put("estado", cita.getEstado());
        json.put("fecha_registro", iso(cita.getFechaRegistro()));
        json.put("observaciones", cita.getObservaciones());
        json.put("origen", cita.getNombreOrigen());
        json.put("destino", cita.getNombreDestino());
        json.put("cliente", mapa(
                "dni", cita.getDniCliente(),
                "nombre_completo", cita.getNombreCliente(),
                "telefono", cita.getTelefonoCliente()));
        return json;
    }

    // --------------------------------------------------------- reporte del dia
    private Map<String, Object> jsonReporte(String fechaPedida) throws ErrorApi {
        LocalDate fecha;
        try {
            fecha = (fechaPedida == null) ? LocalDate.now() : LocalDate.parse(fechaPedida);
        } catch (DateTimeParseException error) {
            throw new ErrorApi(400, "La fecha debe tener el formato AAAA-MM-DD.");
        }
        String dia = fecha.toString();

        int cantidad = 0;
        int activos = 0;
        int anulados = 0;
        double monto = 0;
        double montoAnulado = 0;
        Map<String, double[]> porMetodoVentas = new LinkedHashMap<>();
        Map<String, Integer> cantidadPorMetodoVentas = new LinkedHashMap<>();

        for (Map<String, Object> venta : ventas.listarVentas()) {
            if (!dia.equals(isoDia(venta.get("fechaEmision")))) {
                continue;
            }
            cantidad++;
            boolean activo = "ACTIVO".equalsIgnoreCase(String.valueOf(venta.get("estadoPasaje")));
            double precio = decimal(venta.get("precioPagado"));
            if (activo) {
                activos++;
                monto += precio;
                String metodo = String.valueOf(
                        venta.getOrDefault("metodoPago", "SIN DATO"));
                if (metodo == null || "null".equals(metodo)) {
                    metodo = "SIN DATO";
                }
                double[] acumulado = porMetodoVentas.computeIfAbsent(metodo, k -> new double[1]);
                acumulado[0] += precio;
                cantidadPorMetodoVentas.merge(metodo, 1, Integer::sum);
            } else {
                anulados++;
                montoAnulado += precio;
            }
        }

        int encCantidad = 0;
        int encAnuladas = 0;
        double encMonto = 0;
        Map<String, double[]> porEstadoEnc = new LinkedHashMap<>();
        Map<String, Integer> cantidadPorEstadoEnc = new LinkedHashMap<>();
        Map<String, double[]> porMetodoEnc = new LinkedHashMap<>();
        Map<String, Integer> cantidadPorMetodoEnc = new LinkedHashMap<>();

        for (Map<String, Object> enc : encomiendas.listarEncomiendas()) {
            if (!dia.equals(isoDia(enc.get("fechaEnvio")))) {
                continue;
            }
            encCantidad++;
            String estadoEnc = String.valueOf(enc.get("estado"));
            double precio = decimal(enc.get("precioEnvio"));
            if ("ANULADO".equalsIgnoreCase(estadoEnc)) {
                encAnuladas++;
            } else {
                encMonto += precio;
                String metodo = String.valueOf(enc.getOrDefault("metodoPago", "SIN DATO"));
                if (metodo == null || "null".equals(metodo)) {
                    metodo = "SIN DATO";
                }
                porMetodoEnc.computeIfAbsent(metodo, k -> new double[1])[0] += precio;
                cantidadPorMetodoEnc.merge(metodo, 1, Integer::sum);
            }
            porEstadoEnc.computeIfAbsent(estadoEnc, k -> new double[1])[0] += precio;
            cantidadPorEstadoEnc.merge(estadoEnc, 1, Integer::sum);
        }

        List<Object> metodosVentas = new ArrayList<>();
        for (Map.Entry<String, double[]> entrada : porMetodoVentas.entrySet()) {
            metodosVentas.add(mapa(
                    "metodo_pago", entrada.getKey(),
                    "cantidad", cantidadPorMetodoVentas.getOrDefault(entrada.getKey(), 0),
                    "monto", redondear(entrada.getValue()[0])));
        }
        List<Object> estadosEnc = new ArrayList<>();
        for (Map.Entry<String, double[]> entrada : porEstadoEnc.entrySet()) {
            estadosEnc.add(mapa(
                    "estado", entrada.getKey(),
                    "cantidad", cantidadPorEstadoEnc.getOrDefault(entrada.getKey(), 0),
                    "monto", redondear(entrada.getValue()[0])));
        }
        List<Object> metodosEnc = new ArrayList<>();
        for (Map.Entry<String, double[]> entrada : porMetodoEnc.entrySet()) {
            metodosEnc.add(mapa(
                    "metodo_pago", entrada.getKey(),
                    "cantidad", cantidadPorMetodoEnc.getOrDefault(entrada.getKey(), 0),
                    "monto", redondear(entrada.getValue()[0])));
        }

        return mapa(
                "fecha", dia,
                "ventas", mapa(
                        "cantidad", cantidad,
                        "activos", activos,
                        "anulados", anulados,
                        "monto", redondear(monto),
                        "monto_anulado", redondear(montoAnulado),
                        "por_metodo", metodosVentas),
                "encomiendas", mapa(
                        "cantidad", encCantidad,
                        "anuladas", encAnuladas,
                        "monto", redondear(encMonto),
                        "por_estado", estadosEnc,
                        "por_metodo", metodosEnc));
    }

    // -------------------------------------------------------------- auxiliares
    private Bus buscarBus(String placa) {
        for (Bus bus : buses.listarBuses()) {
            if (placa.equalsIgnoreCase(bus.getPlaca())) {
                return bus;
            }
        }
        return null;
    }

    private Conductor buscarConductor(String dni) {
        for (Conductor conductor : conductores.listarConductores()) {
            if (dni.equals(conductor.getDni())) {
                return conductor;
            }
        }
        return null;
    }

    private Ciudad buscarCiudad(String nombre) {
        for (Ciudad ciudad : ciudades.listarTodas()) {
            if (nombre.equalsIgnoreCase(ciudad.getNombre())) {
                return ciudad;
            }
        }
        return null;
    }

    private static String iso(Object valor) {
        if (valor == null) {
            return null;
        }
        if (valor instanceof Timestamp) {
            return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format((Timestamp) valor);
        }
        if (valor instanceof java.util.Date) {
            return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format((java.util.Date) valor);
        }
        String texto = String.valueOf(valor);
        if (texto.length() > 10 && texto.charAt(10) == ' ') {
            texto = texto.substring(0, 10) + "T" + texto.substring(11);
        }
        return texto;
    }

    private static String isoDia(Object valor) {
        if (valor instanceof Timestamp) {
            return new SimpleDateFormat("yyyy-MM-dd").format((Timestamp) valor);
        }
        if (valor instanceof java.util.Date) {
            return new SimpleDateFormat("yyyy-MM-dd").format((java.util.Date) valor);
        }
        String texto = iso(valor);
        return (texto != null && texto.length() >= 10) ? texto.substring(0, 10) : null;
    }

    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static int entero(Object valor) {
        return (valor instanceof Number) ? ((Number) valor).intValue() : 0;
    }

    private static double decimal(Object valor) {
        return (valor instanceof Number) ? ((Number) valor).doubleValue() : 0d;
    }

    /** Error del puente con su codigo HTTP. */
    private static final class ErrorApi extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int codigo;

        ErrorApi(int codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }
    }
}
