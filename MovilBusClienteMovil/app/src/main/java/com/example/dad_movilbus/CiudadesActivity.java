package com.example.dad_movilbus;

import android.content.Intent;

import com.example.dad_movilbus.model.Ciudad;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Directorio de ciudades y departamentos. */
public class CiudadesActivity extends ListaAdminActivity {

    @Override
    protected String titulo() {
        return getString(R.string.titulo_ciudades);
    }

    @Override
    protected String rutaApi() {
        return "ciudades";
    }

    @Override
    protected String claveLista() {
        return "ciudades";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Ciudad ciudad = Ciudad.desdeJson(objeto);
            filas.add(new Fila(ciudad.titulo(), ciudad.subtitulo(), ciudad.estado, ciudad));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        Ciudad ciudad = (Ciudad) fila.dato;
        Intent intencion = new Intent(this, CiudadFormActivity.class);
        intencion.putExtra(CiudadFormActivity.EXTRA_ID, ciudad.idCiudad);
        startActivity(intencion);
    }

    @Override
    protected void alCrear() {
        startActivity(new Intent(this, CiudadFormActivity.class));
    }
}
