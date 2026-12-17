package com.example.dad_movilbus.model;

import org.json.JSONObject;

public class Tripulante {

    public final int idConductor;
    public final String nombre;
    public final String apellido;
    public final String rol;

    public Tripulante(int idConductor, String nombre, String apellido, String rol) {
        this.idConductor = idConductor;
        this.nombre = nombre;
        this.apellido = apellido;
        this.rol = rol;
    }

    public static Tripulante desdeJson(JSONObject json) {
        return new Tripulante(
                json.optInt("id_conductor"),
                json.optString("nombre"),
                json.optString("apellido"),
                json.optString("rol_tripulacion")
        );
    }

    public String nombreCompleto() {
        return nombre + " " + apellido;
    }

    @Override
    public String toString() {
        return nombreCompleto() + " · " + rol;
    }
}
