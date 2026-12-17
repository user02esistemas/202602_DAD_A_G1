package com.example.dad_movilbus.util;

import org.json.JSONObject;

/** Lectura segura de campos de texto que la API puede devolver como null. */
public final class Json {

    private Json() {
    }

    /**
     * Devuelve el texto del campo, o "" si el objeto o el campo son nulos.
     * org.json convertiría un null en el texto "null", que acabaría en pantalla.
     */
    public static String texto(JSONObject json, String clave) {
        if (json == null || json.isNull(clave)) {
            return "";
        }
        return json.optString(clave).trim();
    }
}
