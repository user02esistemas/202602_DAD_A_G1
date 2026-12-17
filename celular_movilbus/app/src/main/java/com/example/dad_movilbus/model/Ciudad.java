package com.example.dad_movilbus.model;

import org.json.JSONObject;

public class Ciudad {

    public final int idCiudad;
    public final String nombre;
    public final String departamento;
    public final String estado;

    public Ciudad(int idCiudad, String nombre, String departamento, String estado) {
        this.idCiudad = idCiudad;
        this.nombre = nombre;
        this.departamento = departamento;
        this.estado = estado;
    }

    public static Ciudad desdeJson(JSONObject json) {
        return new Ciudad(
                json.optInt("id_ciudad"),
                json.optString("nombre"),
                json.optString("departamento"),
                json.optString("estado")
        );
    }

    public String titulo() {
        return nombre;
    }

    public String subtitulo() {
        return departamento;
    }

    @Override
    public String toString() {
        return nombre + " (" + departamento + ")";
    }
}
