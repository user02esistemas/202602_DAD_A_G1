package com.example.dad_movilbus.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Conversión entre las fechas ISO de la API y texto legible en el celular. */
public final class Fechas {

    private static final String FORMATO_API = "yyyy-MM-dd'T'HH:mm:ss";

    private Fechas() {
    }

    public static String paraMostrar(String iso) {
        if (iso == null || iso.isEmpty()) {
            return "—";
        }
        try {
            Date fecha = new SimpleDateFormat(FORMATO_API, Locale.US).parse(iso);
            if (fecha == null) {
                return iso;
            }
            return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(fecha);
        } catch (ParseException error) {
            return iso;
        }
    }

    /** Convierte una fecha sin hora (2026-12-01) a 01/12/2026. */
    public static String paraMostrarFecha(String iso) {
        if (iso == null || iso.isEmpty()) {
            return "—";
        }
        try {
            Date fecha = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            if (fecha == null) {
                return iso;
            }
            return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(fecha);
        } catch (ParseException error) {
            return iso;
        }
    }

    /** Arma la cadena que espera la API: 2026-11-10T08:30 */
    public static String paraApi(int anio, int mes, int dia, int hora, int minuto) {
        return String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d", anio, mes, dia, hora, minuto);
    }
}
