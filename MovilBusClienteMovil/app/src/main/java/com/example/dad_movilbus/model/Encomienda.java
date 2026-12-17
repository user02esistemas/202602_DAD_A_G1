package com.example.dad_movilbus.model;

import com.example.dad_movilbus.util.Fechas;
import com.example.dad_movilbus.util.Json;

import org.json.JSONObject;

import java.util.Locale;

/** Una encomienda, tal como la devuelve /api/encomiendas y la tabla del web. */
public class Encomienda {

    public final int idEncomienda;
    public final String descripcion;
    public final double pesoKg;
    public final double precioEnvio;
    public final String estado;
    public final String fechaEnvio;
    public final String fechaEntrega;
    public final int idViaje;
    public final String fechaSalida;
    public final String origen;
    public final String destino;
    public final String placa;
    public final String dniRemitente;
    public final String nombreRemitente;
    public final String dniDestinatario;
    public final String nombreDestinatario;
    public final String metodoPago;
    public final String vendedor;
    public final double montoPago;

    public Encomienda(int idEncomienda, String descripcion, double pesoKg, double precioEnvio,
                      String estado, String fechaEnvio, String fechaEntrega, int idViaje,
                      String fechaSalida, String origen, String destino, String placa,
                      String dniRemitente, String nombreRemitente, String dniDestinatario,
                      String nombreDestinatario, String metodoPago, String vendedor,
                      double montoPago) {
        this.idEncomienda = idEncomienda;
        this.descripcion = descripcion;
        this.pesoKg = pesoKg;
        this.precioEnvio = precioEnvio;
        this.estado = estado;
        this.fechaEnvio = fechaEnvio;
        this.fechaEntrega = fechaEntrega;
        this.idViaje = idViaje;
        this.fechaSalida = fechaSalida;
        this.origen = origen;
        this.destino = destino;
        this.placa = placa;
        this.dniRemitente = dniRemitente;
        this.nombreRemitente = nombreRemitente;
        this.dniDestinatario = dniDestinatario;
        this.nombreDestinatario = nombreDestinatario;
        this.metodoPago = metodoPago;
        this.vendedor = vendedor;
        this.montoPago = montoPago;
    }

    public static Encomienda desdeJson(JSONObject json) {
        JSONObject viaje = json.optJSONObject("viaje");
        JSONObject remitente = json.optJSONObject("remitente");
        JSONObject destinatario = json.optJSONObject("destinatario");
        JSONObject pago = json.optJSONObject("pago");
        return new Encomienda(
                json.optInt("id_encomienda"),
                json.optString("descripcion"),
                json.optDouble("peso_kg", 0),
                json.optDouble("precio_envio", 0),
                json.optString("estado"),
                Json.texto(json, "fecha_envio"),
                Json.texto(json, "fecha_entrega_real"),
                viaje == null ? 0 : viaje.optInt("id_viaje"),
                viaje == null ? "" : viaje.optString("fecha_hora_salida"),
                viaje == null ? "" : viaje.optString("origen"),
                viaje == null ? "" : viaje.optString("destino"),
                viaje == null ? "" : viaje.optString("placa"),
                remitente == null ? "" : remitente.optString("dni"),
                remitente == null ? "" : remitente.optString("nombre_completo"),
                destinatario == null ? "" : destinatario.optString("dni"),
                destinatario == null ? "" : destinatario.optString("nombre_completo"),
                Json.texto(pago, "metodo_pago"),
                Json.texto(pago, "vendedor"),
                pago == null ? 0 : pago.optDouble("monto_total", 0));
    }

    public String titulo() {
        return descripcion;
    }

    public String subtitulo() {
        return "#" + idEncomienda + " · " + origen + " → " + destino + " · "
                + String.format(Locale.getDefault(), "%.1f", pesoKg) + " kg · S/ " + dinero(precioEnvio);
    }

    /** Detalle que se muestra al tocar una encomienda del listado. */
    public String detalle() {
        StringBuilder texto = new StringBuilder();
        texto.append("Remitente: ").append(nombreRemitente).append(" (DNI ").append(dniRemitente).append(")\n");
        texto.append("Destinatario: ").append(nombreDestinatario).append(" (DNI ").append(dniDestinatario).append(")\n");
        texto.append("Viaje #").append(idViaje).append(" · ").append(placa).append("\n");
        texto.append("Salida: ").append(Fechas.paraMostrar(fechaSalida)).append("\n");
        texto.append("Peso: ").append(String.format(Locale.getDefault(), "%.1f", pesoKg)).append(" kg\n");
        texto.append("Costo: S/ ").append(dinero(precioEnvio)).append("\n");
        if (!metodoPago.isEmpty()) {
            texto.append("Pago: ").append(metodoPago);
            if (!vendedor.isEmpty()) {
                texto.append(" · atendió ").append(vendedor);
            }
            texto.append("\n");
        }
        texto.append("Registro: ").append(Fechas.paraMostrar(fechaEnvio));
        if (!fechaEntrega.isEmpty()) {
            texto.append("\nEntregado: ").append(Fechas.paraMostrar(fechaEntrega));
        }
        return texto.toString();
    }

    public static String dinero(double monto) {
        return String.format(Locale.getDefault(), "%.2f", monto);
    }
}
