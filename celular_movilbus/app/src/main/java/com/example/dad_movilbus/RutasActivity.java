package com.example.dad_movilbus;

import android.content.Intent;

import com.example.dad_movilbus.model.Ruta;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Rutas comerciales con tarifa base. */
public class RutasActivity extends ListaAdminActivity {

    @Override
    protected String titulo() {
        return getString(R.string.titulo_rutas);
    }

    @Override
    protected String rutaApi() {
        return "rutas";
    }

    @Override
    protected String claveLista() {
        return "rutas";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Ruta ruta = Ruta.desdeJson(objeto);
            filas.add(new Fila(ruta.titulo(), ruta.subtitulo(), ruta.estado, ruta));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        Ruta ruta = (Ruta) fila.dato;
        Intent intencion = new Intent(this, RutaFormActivity.class);
        intencion.putExtra(RutaFormActivity.EXTRA_ID, ruta.idRuta);
        startActivity(intencion);
    }

    @Override
    protected void alCrear() {
        startActivity(new Intent(this, RutaFormActivity.class));
    }
}
