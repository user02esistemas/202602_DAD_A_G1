package com.example.dad_movilbus.model;

import org.json.JSONObject;

public class Bus {

    public final int idBus;
    public final String placa;
    public final String marca;
    public final String modelo;
    public final int capacidadAsientos;
    public final int cantidadPisos;
    public final String estado;
    public final int idServicio;
    public final String nombreServicio;
    public final int asientosGenerados;

    public Bus(int idBus, String placa, String marca, String modelo, int capacidadAsientos,
               int cantidadPisos, String estado, int idServicio, String nombreServicio,
               int asientosGenerados) {
        this.idBus = idBus;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.capacidadAsientos = capacidadAsientos;
        this.cantidadPisos = cantidadPisos;
        this.estado = estado;
        this.idServicio = idServicio;
        this.nombreServicio = nombreServicio;
        this.asientosGenerados = asientosGenerados;
    }

    public static Bus desdeJson(JSONObject json) {
        return new Bus(
                json.optInt("id_bus"),
                json.optString("placa"),
                json.optString("marca"),
                json.optString("modelo"),
                json.optInt("capacidad_asientos"),
                json.optInt("cantidad_pisos", 1),
                json.optString("estado"),
                json.optInt("id_servicio"),
                json.optString("nombre_servicio"),
                json.optInt("asientos_generados")
        );
    }

    public String titulo() {
        return placa;
    }

    public String subtitulo() {
        return marca + " " + modelo + " · " + capacidadAsientos + " asientos · "
                + cantidadPisos + (cantidadPisos == 1 ? " piso" : " pisos");
    }
}
