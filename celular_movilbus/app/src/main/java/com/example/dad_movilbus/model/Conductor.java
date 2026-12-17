package com.example.dad_movilbus.model;

import org.json.JSONObject;

public class Conductor {

    public final int idConductor;
    public final String dni;
    public final String nombre;
    public final String apellido;
    public final String nroLicencia;
    public final String estado;

    public Conductor(int idConductor, String dni, String nombre, String apellido,
                     String nroLicencia, String estado) {
        this.idConductor = idConductor;
        this.dni = dni;
        this.nombre = nombre;
        this.apellido = apellido;
        this.nroLicencia = nroLicencia;
        this.estado = estado;
    }

    public static Conductor desdeJson(JSONObject json) {
        return new Conductor(
                json.optInt("id_conductor"),
                json.optString("dni"),
                json.optString("nombre"),
                json.optString("apellido"),
                json.optString("nro_licencia"),
                json.optString("estado")
        );
    }

    public String nombreCompleto() {
        return nombre + " " + apellido;
    }

    public String titulo() {
        return nombreCompleto();
    }

    public String subtitulo() {
        return "DNI " + dni + " · Lic. " + nroLicencia;
    }

    @Override
    public String toString() {
        return nombreCompleto() + " (" + dni + ")";
    }
}
