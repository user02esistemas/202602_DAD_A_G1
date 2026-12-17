package com.example.dad_movilbus.model;

import com.example.dad_movilbus.util.Fechas;

import org.json.JSONObject;

import java.util.Locale;

/** Un pasaje vendido, tal como lo devuelve /api/ventas y el historial del web. */
public class Venta {

    public final int idPasaje;
    public final int idViaje;
    public final double precioPagado;
    public final String estado;
    public final String fechaEmision;
    public final String dniCliente;
    public final String nombreCliente;
    public final String apellidoCliente;
    public final String origen;
    public final String destino;
    public final String placa;
    public final String nombreServicio;
    public final String fechaSalida;
    public final int numeroAsiento;
    public final int piso;
    public final String tipoAsiento;
    public final String metodoPago;
    public final String vendedor;

    public Venta(int idPasaje, int idViaje, double precioPagado, String estado,
                 String fechaEmision, String dniCliente, String nombreCliente,
                 String apellidoCliente, String origen, String destino, String placa,
                 String nombreServicio, String fechaSalida, int numeroAsiento, int piso,
                 String tipoAsiento, String metodoPago, String vendedor) {
        this.idPasaje = idPasaje;
        this.idViaje = idViaje;
        this.precioPagado = precioPagado;
        this.estado = estado;
        this.fechaEmision = fechaEmision;
        this.dniCliente = dniCliente;
        this.nombreCliente = nombreCliente;
        this.apellidoCliente = apellidoCliente;
        this.origen = origen;
        this.destino = destino;
        this.placa = placa;
        this.nombreServicio = nombreServicio;
        this.fechaSalida = fechaSalida;
        this.numeroAsiento = numeroAsiento;
        this.piso = piso;
        this.tipoAsiento = tipoAsiento;
        this.metodoPago = metodoPago;
        this.vendedor = vendedor;
    }

    public static Venta desdeJson(JSONObject json) {
        JSONObject cliente = json.optJSONObject("cliente");
        JSONObject viaje = json.optJSONObject("viaje");
        JSONObject asiento = json.optJSONObject("asiento");
        JSONObject pago = json.optJSONObject("pago");
        return new Venta(
                json.optInt("id_pasaje"),
                json.optInt("id_viaje"),
                json.optDouble("precio_pagado", 0),
                json.optString("estado"),
                json.optString("fecha_emision"),
                cliente == null ? "" : cliente.optString("dni"),
                cliente == null ? "" : cliente.optString("nombre"),
                cliente == null ? "" : cliente.optString("apellido"),
                viaje == null ? "" : viaje.optString("origen"),
                viaje == null ? "" : viaje.optString("destino"),
                viaje == null ? "" : viaje.optString("placa"),
                viaje == null ? "" : viaje.optString("nombre_servicio"),
                viaje == null ? "" : viaje.optString("fecha_hora_salida"),
                asiento == null ? 0 : asiento.optInt("numero_asiento"),
                asiento == null ? 0 : asiento.optInt("piso"),
                asiento == null ? "" : asiento.optString("tipo_asiento"),
                pago == null ? "" : pago.optString("metodo_pago"),
                pago == null ? "" : pago.optString("vendedor"));
    }

    public String titulo() {
        return (nombreCliente + " " + apellidoCliente).trim();
    }

    public String subtitulo() {
        return "Pasaje #" + idPasaje + " · " + origen + " → " + destino
                + " · Asiento " + numeroAsiento + " · S/ " + dinero(precioPagado);
    }

    /** Detalle que se muestra al tocar un pasaje del historial. */
    public String detalle() {
        StringBuilder texto = new StringBuilder();
        texto.append("DNI: ").append(dniCliente).append("\n");
        texto.append("Salida: ").append(Fechas.paraMostrar(fechaSalida)).append("\n");
        texto.append("Bus: ").append(placa).append(" · ").append(nombreServicio).append("\n");
        texto.append("Asiento: ").append(numeroAsiento).append(" (piso ").append(piso)
                .append(", ").append(tipoAsiento).append(")\n");
        texto.append("Precio: S/ ").append(dinero(precioPagado)).append("\n");
        if (!metodoPago.isEmpty()) {
            texto.append("Pago: ").append(metodoPago);
            if (!vendedor.isEmpty()) {
                texto.append(" · atendió ").append(vendedor);
            }
            texto.append("\n");
        }
        texto.append("Emisión: ").append(Fechas.paraMostrar(fechaEmision));
        return texto.toString();
    }

    public static String dinero(double monto) {
        return String.format(Locale.getDefault(), "%.2f", monto);
    }
}
