package com.example.dad_movilbus.model;

import com.example.dad_movilbus.util.Fechas;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Viaje {

    public final int idViaje;
    public final int idRuta;
    public final int idBus;
    public final String nombreRuta;
    public final String origen;
    public final String destino;
    public final String placa;
    public final String marca;
    public final String modelo;
    public final String fechaSalida;
    public final String fechaLlegada;
    public final String estado;
    public final List<Tripulante> tripulacion;

    public Viaje(int idViaje, int idRuta, int idBus, String nombreRuta, String origen,
                 String destino, String placa, String marca, String modelo, String fechaSalida,
                 String fechaLlegada, String estado, List<Tripulante> tripulacion) {
        this.idViaje = idViaje;
        this.idRuta = idRuta;
        this.idBus = idBus;
        this.nombreRuta = nombreRuta;
        this.origen = origen;
        this.destino = destino;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.fechaSalida = fechaSalida;
        this.fechaLlegada = fechaLlegada;
        this.estado = estado;
        this.tripulacion = tripulacion;
    }

    public static Viaje desdeJson(JSONObject json) {
        List<Tripulante> tripulacion = new ArrayList<>();
        JSONArray arreglo = json.optJSONArray("tripulacion");
        if (arreglo != null) {
            for (int i = 0; i < arreglo.length(); i++) {
                JSONObject item = arreglo.optJSONObject(i);
                if (item != null) {
                    tripulacion.add(Tripulante.desdeJson(item));
                }
            }
        }
        return new Viaje(
                json.optInt("id_viaje"),
                json.optInt("id_ruta"),
                json.optInt("id_bus"),
                json.optString("nombre_ruta"),
                json.optString("origen"),
                json.optString("destino"),
                json.optString("placa"),
                json.optString("marca"),
                json.optString("modelo"),
                json.optString("fecha_hora_salida"),
                json.optString("fecha_hora_llegada_estimada"),
                json.optString("estado"),
                tripulacion
        );
    }

    public String titulo() {
        return nombreRuta;
    }

    public String subtitulo() {
        StringBuilder texto = new StringBuilder();
        texto.append("Salida ").append(Fechas.paraMostrar(fechaSalida));
        texto.append(" · Bus ").append(placa);
        if (!tripulacion.isEmpty()) {
            texto.append(" · ");
            for (int i = 0; i < tripulacion.size(); i++) {
                if (i > 0) {
                    texto.append(", ");
                }
                texto.append(tripulacion.get(i).nombreCompleto());
            }
        }
        return texto.toString();
    }
}
