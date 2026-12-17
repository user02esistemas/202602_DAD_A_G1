package com.example.dad_movilbus;

import android.content.Intent;

import com.example.dad_movilbus.model.Viaje;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Programación de viajes: listado de salidas y cancelación de un viaje. */
public class ViajesActivity extends ListaAdminActivity {

    @Override
    protected String titulo() {
        return getString(R.string.titulo_viajes);
    }

    @Override
    protected String rutaApi() {
        return "viajes";
    }

    @Override
    protected String claveLista() {
        return "viajes";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Viaje viaje = Viaje.desdeJson(objeto);
            filas.add(new Fila(viaje.titulo(), viaje.subtitulo(), viaje.estado, viaje));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        final Viaje viaje = (Viaje) fila.dato;
        boolean sePuedeCancelar = api.getSesion().esAdministrador()
                && "PROGRAMADO".equalsIgnoreCase(viaje.estado);

        MaterialAlertDialogBuilder dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(viaje.titulo())
                .setMessage(viaje.subtitulo())
                .setNegativeButton(R.string.accion_cancelar, null);

        if (sePuedeCancelar) {
            dialogo.setPositiveButton(R.string.viaje_cancelar,
                    (d, boton) -> cancelar(viaje));
        }
        dialogo.show();
    }

    private void cancelar(Viaje viaje) {
        api.post("viajes/" + viaje.idViaje + "/cancelar", new JSONObject(),
                (respuesta, error) -> {
                    if (isFinishing()) {
                        return;
                    }
                    if (error != null) {
                        aviso(error);
                        return;
                    }
                    aviso(getString(R.string.viaje_cancelado));
                    cargar();
                });
    }

    /** La app no edita viajes existentes: el servidor calcula la llegada y asigna roles. */
    @Override
    protected void alCrear() {
        startActivity(new Intent(this, ViajeFormActivity.class));
    }
}
