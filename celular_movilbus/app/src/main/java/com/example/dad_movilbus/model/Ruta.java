package com.example.dad_movilbus.model;

import org.json.JSONObject;

import java.util.Locale;

public class Ruta {

    public final int idRuta;
    public final int idOrigen;
    public final int idDestino;
    public final String origen;
    public final String destino;
    public final double duracionHoras;
    public final double precioBase;
    public final String estado;

    public Ruta(int idRuta, int idOrigen, int idDestino, String origen, String destino,
                double duracionHoras, double precioBase, String estado) {
        this.idRuta = idRuta;
        this.idOrigen = idOrigen;
        this.idDestino = idDestino;
        this.origen = origen;
        this.destino = destino;
        this.duracionHoras = duracionHoras;
        this.precioBase = precioBase;
        this.estado = estado;
    }

    public static Ruta desdeJson(JSONObject json) {
        return new Ruta(
                json.optInt("id_ruta"),
                json.optInt("id_origen"),
                json.optInt("id_destino"),
                json.optString("origen"),
                json.optString("destino"),
                json.optDouble("duracion_horas"),
                json.optDouble("precio_base"),
                json.optString("estado")
        );
    }

    public String titulo() {
        return origen + " → " + destino;
    }

    public String subtitulo() {
        return String.format(Locale.US, "%.1f h · S/ %.2f", duracionHoras, precioBase);
    }

    @Override
    public String toString() {
        return titulo();
    }
}
