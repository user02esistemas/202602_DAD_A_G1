package com.example.dad_movilbus.model;

import com.example.dad_movilbus.util.Fechas;
import com.example.dad_movilbus.util.Json;

import org.json.JSONObject;

/** Una cita de encomienda agendada por un cliente desde el sitio web. */
public class Cita {

    public final int idCita;
    public final String descripcion;
    public final double pesoEstimado;
    public final String fechaPreferida;
    public final String horaPreferida;
    public final String estado;
    public final String fechaRegistro;
    public final String observaciones;
    public final String dniCliente;
    public final String nombreCliente;
    public final String telefono;
    public final String origen;
    public final String destino;

    public Cita(int idCita, String descripcion, double pesoEstimado, String fechaPreferida,
                String horaPreferida, String estado, String fechaRegistro, String observaciones,
                String dniCliente, String nombreCliente, String telefono, String origen,
                String destino) {
        this.idCita = idCita;
        this.descripcion = descripcion;
        this.pesoEstimado = pesoEstimado;
        this.fechaPreferida = fechaPreferida;
        this.horaPreferida = horaPreferida;
        this.estado = estado;
        this.fechaRegistro = fechaRegistro;
        this.observaciones = observaciones;
        this.dniCliente = dniCliente;
        this.nombreCliente = nombreCliente;
        this.telefono = telefono;
        this.origen = origen;
        this.destino = destino;
    }

    public static Cita desdeJson(JSONObject json) {
        JSONObject cliente = json.optJSONObject("cliente");
        return new Cita(
                json.optInt("id_cita"),
                json.optString("descripcion"),
                json.optDouble("peso_estimado", 0),
                json.optString("fecha_preferida"),
                json.optString("hora_preferida"),
                json.optString("estado"),
                json.optString("fecha_registro"),
                Json.texto(json, "observaciones"),
                Json.texto(cliente, "dni"),
                Json.texto(cliente, "nombre_completo"),
                Json.texto(cliente, "telefono"),
                json.optString("origen"),
                json.optString("destino"));
    }

    public String titulo() {
        return nombreCliente;
    }

    public String subtitulo() {
        return "#" + idCita + " · " + origen + " → " + destino + " · "
                + Fechas.paraMostrarFecha(fechaPreferida) + " " + horaPreferida;
    }

    public String detalle() {
        StringBuilder texto = new StringBuilder();
        texto.append("DNI: ").append(dniCliente).append("\n");
        if (!telefono.isEmpty()) {
            texto.append("Teléfono: ").append(telefono).append("\n");
        }
        texto.append("Ruta: ").append(origen).append(" → ").append(destino).append("\n");
        texto.append("Fecha preferida: ").append(Fechas.paraMostrarFecha(fechaPreferida))
                .append(" ").append(horaPreferida).append("\n");
        texto.append("Peso estimado: ").append(String.format(java.util.Locale.getDefault(), "%.1f", pesoEstimado)).append(" kg\n");
        texto.append("Contenido: ").append(descripcion).append("\n");
        if (!observaciones.isEmpty()) {
            texto.append("Observaciones: ").append(observaciones).append("\n");
        }
        texto.append("Registrada: ").append(Fechas.paraMostrar(fechaRegistro));
        return texto.toString();
    }
}
