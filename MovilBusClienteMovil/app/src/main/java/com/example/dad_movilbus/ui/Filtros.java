package com.example.dad_movilbus.ui;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;

import com.example.dad_movilbus.R;

import java.util.ArrayList;
import java.util.List;

/** Filtros de una lista: DNI del cliente y estado del registro (ambos opcionales). */
public class Filtros {

    private String dni = "";
    private String estado = "";

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni == null ? "" : dni.trim();
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado == null ? "" : estado.trim();
    }

    public boolean activo() {
        return !dni.isEmpty() || !estado.isEmpty();
    }

    /** Query para la API, por ejemplo "?dni=12345678&estado=ACTIVO". */
    public String consulta() {
        StringBuilder texto = new StringBuilder();
        if (!dni.isEmpty()) {
            texto.append("?dni=").append(Uri.encode(dni));
        }
        if (!estado.isEmpty()) {
            texto.append(texto.length() == 0 ? '?' : '&').append("estado=").append(Uri.encode(estado));
        }
        return texto.toString();
    }

    /** Texto corto para mostrar bajo el título de la pantalla. */
    public String resumen(Context contexto) {
        List<String> partes = new ArrayList<>();
        if (!dni.isEmpty()) {
            partes.add(contexto.getString(R.string.filtro_resumen_dni, dni));
        }
        if (!estado.isEmpty()) {
            partes.add(estado);
        }
        return TextUtils.join(" · ", partes);
    }
}
