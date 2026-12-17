package com.example.dad_movilbus.model;

import org.json.JSONObject;

public class Servicio {

    public final int idServicio;
    public final String nombre;
    public final String descripcion;

    public Servicio(int idServicio, String nombre, String descripcion) {
        this.idServicio = idServicio;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public static Servicio desdeJson(JSONObject json) {
        return new Servicio(
                json.optInt("id_servicio"),
                json.optString("nombre_servicio"),
                json.optString("descripcion")
        );
    }

    @Override
    public String toString() {
        return nombre;
    }
}
