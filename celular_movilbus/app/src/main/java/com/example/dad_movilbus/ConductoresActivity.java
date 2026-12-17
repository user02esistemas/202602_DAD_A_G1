package com.example.dad_movilbus;

import android.content.Intent;

import com.example.dad_movilbus.model.Conductor;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Tripulación: listado de conductores con su estado. */
public class ConductoresActivity extends ListaAdminActivity {

    @Override
    protected String titulo() {
        return getString(R.string.titulo_conductores);
    }

    @Override
    protected String rutaApi() {
        return "conductores";
    }

    @Override
    protected String claveLista() {
        return "conductores";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Conductor conductor = Conductor.desdeJson(objeto);
            filas.add(new Fila(conductor.titulo(), conductor.subtitulo(),
                    conductor.estado, conductor));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        Conductor conductor = (Conductor) fila.dato;
        Intent intencion = new Intent(this, ConductorFormActivity.class);
        intencion.putExtra(ConductorFormActivity.EXTRA_ID, conductor.idConductor);
        startActivity(intencion);
    }

    @Override
    protected void alCrear() {
        startActivity(new Intent(this, ConductorFormActivity.class));
    }
}
