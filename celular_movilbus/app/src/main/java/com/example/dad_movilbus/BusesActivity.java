package com.example.dad_movilbus;

import android.content.Intent;

import com.example.dad_movilbus.model.Bus;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Flota de buses: listado y acceso al formulario de alta/edición. */
public class BusesActivity extends ListaAdminActivity {

    @Override
    protected String titulo() {
        return getString(R.string.titulo_buses);
    }

    @Override
    protected String rutaApi() {
        return "buses";
    }

    @Override
    protected String claveLista() {
        return "buses";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Bus bus = Bus.desdeJson(objeto);
            filas.add(new Fila(bus.titulo(), bus.subtitulo() + " · " + bus.nombreServicio,
                    bus.estado, bus));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        Bus bus = (Bus) fila.dato;
        Intent intencion = new Intent(this, BusFormActivity.class);
        intencion.putExtra(BusFormActivity.EXTRA_ID, bus.idBus);
        startActivity(intencion);
    }

    @Override
    protected void alCrear() {
        startActivity(new Intent(this, BusFormActivity.class));
    }
}
