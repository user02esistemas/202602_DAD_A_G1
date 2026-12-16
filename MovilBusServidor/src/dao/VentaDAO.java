package dao;

import Interface.IVenta;
import config.ConexionBD;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementacion remota de la venta de pasajes.
 *
 * Toda la logica transaccional vive en el servidor RMI:
 *   - el precio se calcula aqui (base + tipo de asiento + recargo),
 *   - se bloquea el asiento para evitar doble venta,
 *   - pasaje y pago se graban en una misma transaccion.
 */
public class VentaDAO extends UnicastRemoteObject implements IVenta {

    private static final List<String> METODOS_VALIDOS = List.of(
            "EFECTIVO", "TARJETA", "YAPE", "PLIN", "TRANSFERENCIA");

    public VentaDAO() throws RemoteException {
        super();
    }

    @Override
    public int emitirPasaje(int idViaje, int numeroAsiento, String dni, String nombreCompleto,
                            Integer idVendedor, String metodoPago) throws RemoteException {
        List<Integer> asientos = List.of(numeroAsiento);
        List<String> dnis = List.of(dni);
        List<String> nombres = List.of(nombreCompleto);
        List<Integer> ids = emitirPasajes(idViaje, asientos, dnis, nombres, idVendedor, metodoPago);
        return ids.isEmpty() ? 0 : ids.get(0);
    }

    @Override
    public List<Integer> emitirPasajes(int idViaje, List<Integer> asientos, List<String> dnis,
                                       List<String> nombres, Integer idVendedor,
                                       String metodoPago) throws RemoteException {
        List<Integer> generados = new ArrayList<>();
        if (asientos == null || asientos.isEmpty()
                || dnis == null || nombres == null
                || dnis.size() != asientos.size() || nombres.size() != asientos.size()) {
            return generados;
        }

        String metodo = normalizarMetodo(metodoPago);

        try (Connection con = ConexionBD.getConexion()) {
            con.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            con.setAutoCommit(false);
            try {
                for (int i = 0; i < asientos.size(); i++) {
                    int id = insertarPasaje(con, idViaje, asientos.get(i),
                            dnis.get(i), nombres.get(i), idVendedor, metodo);
                    generados.add(id);
                }
                con.commit();
                return generados;
            } catch (SQLException ex) {
                con.rollback();
                System.err.println("[MovilBus] Venta rechazada: " + ex.getMessage());
                generados.clear();
                return generados;
            }
        } catch (SQLException e) {
            System.err.println("[MovilBus] Error de conexion al vender: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private int insertarPasaje(Connection con, int idViaje, int numeroAsiento,
                               String dni, String nombreCompleto, Integer idVendedor,
                               String metodoPago) throws SQLException {

        // 1. El viaje debe seguir PROGRAMADO.
        String sqlViaje = "SELECT estado FROM Viaje WITH (UPDLOCK, HOLDLOCK) WHERE id_viaje = ?";
        try (PreparedStatement ps = con.prepareStatement(sqlViaje)) {
            ps.setInt(1, idViaje);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("El viaje no existe.");
                }
                if (!"PROGRAMADO".equalsIgnoreCase(rs.getString("estado"))) {
                    throw new SQLException("El viaje no esta PROGRAMADO.");
                }
            }
        }

        // 2. Precio oficial calculado por el servidor y bloqueo del asiento.
        String sqlAsiento = "SELECT ba.id_bus_asiento, "
                + "(r.precio_base + ta.precio_adicional + ba.recargo_ubicacion) AS precio "
                + "FROM Bus_Asiento ba "
                + "INNER JOIN Viaje v ON v.id_bus = ba.id_bus "
                + "INNER JOIN Ruta r ON v.id_ruta = r.id_ruta "
                + "INNER JOIN Tipo_Asiento ta ON ba.id_tipo_asiento = ta.id_tipo_asiento "
                + "WHERE v.id_viaje = ? AND ba.numero_asiento = ?";
        int idBusAsiento;
        double precio;
        try (PreparedStatement ps = con.prepareStatement(sqlAsiento)) {
            ps.setInt(1, idViaje);
            ps.setInt(2, numeroAsiento);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("El asiento " + numeroAsiento + " no pertenece al bus del viaje.");
                }
                idBusAsiento = rs.getInt("id_bus_asiento");
                precio = rs.getDouble("precio");
            }
        }

        // 3. El asiento no debe estar vendido (pasaje ACTIVO).
        String sqlOcupado = "SELECT COUNT(*) FROM Pasaje "
                + "WHERE id_viaje = ? AND id_bus_asiento = ? AND estado = 'ACTIVO'";
        try (PreparedStatement ps = con.prepareStatement(sqlOcupado)) {
            ps.setInt(1, idViaje);
            ps.setInt(2, idBusAsiento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new SQLException("El asiento " + numeroAsiento + " ya fue vendido.");
                }
            }
        }

        // 4. Cliente: se reutiliza por DNI o se crea.
        int idCliente = buscarOCrearCliente(con, dni, nombreCompleto);

        // 5. Emitir el pasaje. La tabla Pasaje tiene UNIQUE (id_viaje, id_bus_asiento),
        //    por lo que un asiento anulado se reemite reutilizando su registro.
        int idPasaje;
        Integer idAnulado = buscarPasajeAnulado(con, idViaje, idBusAsiento);
        if (idAnulado != null) {
            String sqlUpdate = "UPDATE Pasaje SET id_cliente = ?, precio_pagado = ?, "
                    + "estado = 'ACTIVO', fecha_emision = GETDATE() WHERE id_pasaje = ?";
            try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                ps.setInt(1, idCliente);
                ps.setDouble(2, precio);
                ps.setInt(3, idAnulado);
                ps.executeUpdate();
            }
            idPasaje = idAnulado;
        } else {
            String sqlPasaje = "INSERT INTO Pasaje (id_viaje, id_cliente, id_bus_asiento, "
                    + "precio_pagado, estado, fecha_emision) "
                    + "OUTPUT INSERTED.id_pasaje "
                    + "VALUES (?, ?, ?, ?, 'ACTIVO', GETDATE())";
            try (PreparedStatement ps = con.prepareStatement(sqlPasaje)) {
                ps.setInt(1, idViaje);
                ps.setInt(2, idCliente);
                ps.setInt(3, idBusAsiento);
                ps.setDouble(4, precio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No se pudo insertar el pasaje.");
                    }
                    idPasaje = rs.getInt(1);
                }
            }
        }

        // 6. Registrar el pago con el usuario que atendio (si es personal).
        String sqlPago = "INSERT INTO Pago (monto_total, metodo_pago, id_pasaje, id_vendedor) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sqlPago)) {
            ps.setDouble(1, precio);
            ps.setString(2, metodoPago);
            ps.setInt(3, idPasaje);
            if (idVendedor != null) {
                ps.setInt(4, idVendedor);
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.executeUpdate();
        }

        return idPasaje;
    }

    private Integer buscarPasajeAnulado(Connection con, int idViaje, int idBusAsiento) throws SQLException {
        String sql = "SELECT id_pasaje FROM Pasaje WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE id_viaje = ? AND id_bus_asiento = ? AND estado = 'ANULADO'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idViaje);
            ps.setInt(2, idBusAsiento);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private int buscarOCrearCliente(Connection con, String dni, String nombreCompleto) throws SQLException {
        String sqlBuscar = "SELECT id_cliente FROM Cliente WHERE dni = ?";
        try (PreparedStatement ps = con.prepareStatement(sqlBuscar)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_cliente");
                }
            }
        }

        String[] partes = separarNombre(nombreCompleto);
        String sqlCrear = "INSERT INTO Cliente (dni, nombre, apellido) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sqlCrear, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setString(2, partes[0]);
            ps.setString(3, partes[1]);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se pudo crear el cliente con DNI: " + dni);
    }

    private String normalizarMetodo(String metodo) {
        if (metodo == null) {
            return "EFECTIVO";
        }
        String m = metodo.trim().toUpperCase();
        return METODOS_VALIDOS.contains(m) ? m : "EFECTIVO";
    }

    private String[] separarNombre(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            return new String[]{"-", "-"};
        }
        nombreCompleto = nombreCompleto.trim();
        int espacio = nombreCompleto.indexOf(" ");
        if (espacio > 0) {
            return new String[]{nombreCompleto.substring(0, espacio), nombreCompleto.substring(espacio + 1)};
        }
        return new String[]{nombreCompleto, "-"};
    }

    @Override
    public boolean anularPasaje(int idPasaje) throws RemoteException {
        String sql = "UPDATE Pasaje SET estado = 'ANULADO' WHERE id_pasaje = ? AND estado = 'ACTIVO'";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPasaje);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[MovilBus] Error al anular pasaje: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> listarVentas() throws RemoteException {
        return ejecutarListadoVentas(null, null);
    }

    @Override
    public List<Map<String, Object>> listarVentasPorVendedor(int idUsuario) throws RemoteException {
        return ejecutarListadoVentas("AND pg.id_vendedor = ?", String.valueOf(idUsuario));
    }

    @Override
    public List<Map<String, Object>> listarVentasPorCliente(String dniCliente) throws RemoteException {
        return ejecutarListadoVentas("AND c.dni = ?", dniCliente);
    }

    @Override
    public Map<String, Object> obtenerVentaPorId(int idPasaje) throws RemoteException {
        String sql = "SELECT p.id_pasaje, p.fecha_emision, p.precio_pagado, p.estado AS estado_pasaje, "
                + "c.dni AS dni_cliente, c.nombre AS nombre_cliente, c.apellido AS apellido_cliente, "
                + "v.id_viaje, v.fecha_hora_salida, v.fecha_hora_llegada_estimada, "
                + "o.nombre AS origen, d.nombre AS destino, "
                + "b.placa, b.marca, b.modelo, s.nombre_servicio, "
                + "ba.numero_asiento, ba.piso, ta.descripcion AS tipo_asiento, r.precio_base, "
                + "pg.metodo_pago, pg.monto_total "
                + "FROM Pasaje p "
                + "INNER JOIN Viaje v ON p.id_viaje = v.id_viaje "
                + "INNER JOIN Ruta r ON v.id_ruta = r.id_ruta "
                + "INNER JOIN Ciudades o ON r.id_origen = o.id_ciudad "
                + "INNER JOIN Ciudades d ON r.id_destino = d.id_ciudad "
                + "INNER JOIN Bus b ON v.id_bus = b.id_bus "
                + "INNER JOIN Servicio s ON b.id_servicio = s.id_servicio "
                + "INNER JOIN Cliente c ON p.id_cliente = c.id_cliente "
                + "INNER JOIN Bus_Asiento ba ON p.id_bus_asiento = ba.id_bus_asiento "
                + "INNER JOIN Tipo_Asiento ta ON ba.id_tipo_asiento = ta.id_tipo_asiento "
                + "OUTER APPLY (SELECT TOP 1 metodo_pago, monto_total FROM Pago "
                + "             WHERE id_pasaje = p.id_pasaje ORDER BY id_pago DESC) pg "
                + "WHERE p.id_pasaje = ?";

        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPasaje);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> venta = new HashMap<>();
                    venta.put("idPasaje", rs.getInt("id_pasaje"));
                    venta.put("fechaEmision", rs.getTimestamp("fecha_emision"));
                    venta.put("precioPagado", rs.getDouble("precio_pagado"));
                    venta.put("estadoPasaje", rs.getString("estado_pasaje"));
                    venta.put("dniCliente", rs.getString("dni_cliente"));
                    venta.put("nombreCliente", rs.getString("nombre_cliente"));
                    venta.put("apellidoCliente", rs.getString("apellido_cliente"));
                    venta.put("idViaje", rs.getInt("id_viaje"));
                    venta.put("fechaHoraSalida", rs.getTimestamp("fecha_hora_salida"));
                    venta.put("fechaHoraLlegada", rs.getTimestamp("fecha_hora_llegada_estimada"));
                    venta.put("origen", rs.getString("origen"));
                    venta.put("destino", rs.getString("destino"));
                    venta.put("placa", rs.getString("placa"));
                    venta.put("marca", rs.getString("marca"));
                    venta.put("modelo", rs.getString("modelo"));
                    venta.put("nombreServicio", rs.getString("nombre_servicio"));
                    venta.put("numeroAsiento", rs.getInt("numero_asiento"));
                    venta.put("piso", rs.getInt("piso"));
                    venta.put("tipoAsiento", rs.getString("tipo_asiento"));
                    venta.put("precioBase", rs.getDouble("precio_base"));
                    venta.put("metodoPago", rs.getString("metodo_pago"));
                    venta.put("montoTotal", rs.getDouble("monto_total"));
                    return venta;
                }
            }
        } catch (SQLException e) {
            System.err.println("[MovilBus] Error al obtener venta: " + e.getMessage());
        }
        return null;
    }

    @Override
    public List<Map<String, Object>> obtenerVentasPorIds(String idsConcatenados) throws RemoteException {
        List<Map<String, Object>> lista = new ArrayList<>();
        if (idsConcatenados == null || !idsConcatenados.matches("\\d+(,\\d+)*")) {
            return lista;
        }

        String sql = "SELECT p.id_pasaje, p.fecha_emision, p.precio_pagado, p.estado AS estado_pasaje, "
                + "c.dni AS dni_cliente, c.nombre AS nombre_cliente, c.apellido AS apellido_cliente, "
                + "v.id_viaje, v.fecha_hora_salida, v.fecha_hora_llegada_estimada, "
                + "o.nombre AS origen, d.nombre AS destino, "
                + "b.placa, b.marca, b.modelo, s.nombre_servicio, "
                + "ba.numero_asiento, ba.piso, ta.descripcion AS tipo_asiento, r.precio_base "
                + "FROM Pasaje p "
                + "INNER JOIN Viaje v ON p.id_viaje = v.id_viaje "
                + "INNER JOIN Ruta r ON v.id_ruta = r.id_ruta "
                + "INNER JOIN Ciudades o ON r.id_origen = o.id_ciudad "
                + "INNER JOIN Ciudades d ON r.id_destino = d.id_ciudad "
                + "INNER JOIN Bus b ON v.id_bus = b.id_bus "
                + "INNER JOIN Servicio s ON b.id_servicio = s.id_servicio "
                + "INNER JOIN Cliente c ON p.id_cliente = c.id_cliente "
                + "INNER JOIN Bus_Asiento ba ON p.id_bus_asiento = ba.id_bus_asiento "
                + "INNER JOIN Tipo_Asiento ta ON ba.id_tipo_asiento = ta.id_tipo_asiento "
                + "WHERE p.id_pasaje IN (" + idsConcatenados + ") "
                + "ORDER BY p.id_pasaje ASC";

        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> venta = mapVentaDetalle(rs);
                lista.add(venta);
            }
        } catch (SQLException e) {
            System.err.println("[MovilBus] Error al obtener ventas por IDs: " + e.getMessage());
        }
        return lista;
    }

    private Map<String, Object> mapVentaDetalle(ResultSet rs) throws SQLException {
        Map<String, Object> venta = new HashMap<>();
        venta.put("idPasaje", rs.getInt("id_pasaje"));
        venta.put("fechaEmision", rs.getTimestamp("fecha_emision"));
        venta.put("precioPagado", rs.getDouble("precio_pagado"));
        venta.put("estadoPasaje", rs.getString("estado_pasaje"));
        venta.put("dniCliente", rs.getString("dni_cliente"));
        venta.put("nombreCliente", rs.getString("nombre_cliente"));
        venta.put("apellidoCliente", rs.getString("apellido_cliente"));
        venta.put("idViaje", rs.getInt("id_viaje"));
        venta.put("fechaHoraSalida", rs.getTimestamp("fecha_hora_salida"));
        venta.put("fechaHoraLlegada", rs.getTimestamp("fecha_hora_llegada_estimada"));
        venta.put("origen", rs.getString("origen"));
        venta.put("destino", rs.getString("destino"));
        venta.put("placa", rs.getString("placa"));
        venta.put("marca", rs.getString("marca"));
        venta.put("modelo", rs.getString("modelo"));
        venta.put("nombreServicio", rs.getString("nombre_servicio"));
        venta.put("numeroAsiento", rs.getInt("numero_asiento"));
        venta.put("piso", rs.getInt("piso"));
        venta.put("tipoAsiento", rs.getString("tipo_asiento"));
        venta.put("precioBase", rs.getDouble("precio_base"));
        return venta;
    }

    private List<Map<String, Object>> ejecutarListadoVentas(String whereExtra, String parametro) {
        List<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT p.id_pasaje, p.fecha_emision, p.precio_pagado, p.estado AS estado_pasaje, "
                + "c.dni AS dni_cliente, c.nombre AS nombre_cliente, c.apellido AS apellido_cliente, "
                + "v.id_viaje, v.fecha_hora_salida, "
                + "o.nombre AS origen, d.nombre AS destino, "
                + "b.placa, s.nombre_servicio, "
                + "ba.numero_asiento, ba.piso, ta.descripcion AS tipo_asiento, "
                + "pg.monto_total, pg.metodo_pago, pg.fecha_pago, pg.numero_operacion, "
                + "u.username AS vendedor "
                + "FROM Pasaje p "
                + "INNER JOIN Viaje v ON p.id_viaje = v.id_viaje "
                + "INNER JOIN Ruta r ON v.id_ruta = r.id_ruta "
                + "INNER JOIN Ciudades o ON r.id_origen = o.id_ciudad "
                + "INNER JOIN Ciudades d ON r.id_destino = d.id_ciudad "
                + "INNER JOIN Bus b ON v.id_bus = b.id_bus "
                + "INNER JOIN Servicio s ON b.id_servicio = s.id_servicio "
                + "INNER JOIN Cliente c ON p.id_cliente = c.id_cliente "
                + "INNER JOIN Bus_Asiento ba ON p.id_bus_asiento = ba.id_bus_asiento "
                + "INNER JOIN Tipo_Asiento ta ON ba.id_tipo_asiento = ta.id_tipo_asiento "
                + "LEFT JOIN Pago pg ON p.id_pasaje = pg.id_pasaje "
                + "LEFT JOIN Usuarios u ON pg.id_vendedor = u.id_usuario "
                + "WHERE 1=1 " + (whereExtra == null ? "" : whereExtra) + " "
                + "ORDER BY p.fecha_emision DESC";

        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (whereExtra != null && parametro != null) {
                if (whereExtra.contains("id_vendedor")) {
                    ps.setInt(1, Integer.parseInt(parametro));
                } else {
                    ps.setString(1, parametro);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> venta = new HashMap<>();
                    venta.put("idPasaje", rs.getInt("id_pasaje"));
                    venta.put("fechaEmision", rs.getTimestamp("fecha_emision"));
                    venta.put("precioPagado", rs.getDouble("precio_pagado"));
                    venta.put("estadoPasaje", rs.getString("estado_pasaje"));
                    venta.put("dniCliente", rs.getString("dni_cliente"));
                    venta.put("nombreCliente", rs.getString("nombre_cliente"));
                    venta.put("apellidoCliente", rs.getString("apellido_cliente"));
                    venta.put("idViaje", rs.getInt("id_viaje"));
                    venta.put("fechaHoraSalida", rs.getTimestamp("fecha_hora_salida"));
                    venta.put("origen", rs.getString("origen"));
                    venta.put("destino", rs.getString("destino"));
                    venta.put("placa", rs.getString("placa"));
                    venta.put("nombreServicio", rs.getString("nombre_servicio"));
                    venta.put("numeroAsiento", rs.getInt("numero_asiento"));
                    venta.put("piso", rs.getInt("piso"));
                    venta.put("tipoAsiento", rs.getString("tipo_asiento"));
                    venta.put("montoTotal", rs.getDouble("monto_total"));
                    venta.put("metodoPago", rs.getString("metodo_pago"));
                    venta.put("fechaPago", rs.getTimestamp("fecha_pago"));
                    venta.put("numeroOperacion", rs.getString("numero_operacion"));
                    venta.put("vendedor", rs.getString("vendedor"));
                    lista.add(venta);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MovilBus] Error al listar ventas: " + e.getMessage());
        }
        return lista;
    }
}
