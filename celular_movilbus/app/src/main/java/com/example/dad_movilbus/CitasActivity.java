package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.model.Cita;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.ListaAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Citas de encomienda agendadas por los clientes (pestaña "Citas" del web). */
public class CitasActivity extends ListaAdminActivity {

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        // Las citas las agenda el cliente desde el sitio web; aquí solo se gestionan.
        binding.fab.setVisibility(View.GONE);
    }

    @Override
    protected String titulo() {
        return getString(R.string.titulo_citas);
    }

    @Override
    protected String rutaApi() {
        return "citas";
    }

    @Override
    protected String claveLista() {
        return "citas";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Cita cita = Cita.desdeJson(objeto);
            filas.add(new Fila(cita.titulo(), cita.subtitulo(), cita.estado, cita));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        final Cita cita = (Cita) fila.dato;
        // Igual que en encomiendas: dos acciones y se cierra tocando fuera.
        MaterialAlertDialogBuilder dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.cita_etiqueta, cita.idCita))
                .setMessage(cita.detalle());

        if ("PENDIENTE".equalsIgnoreCase(cita.estado)) {
            dialogo.setPositiveButton(R.string.cita_confirmar,
                    (d, boton) -> cambiarEstado(cita, "CONFIRMADA"));
            dialogo.setNegativeButton(R.string.cita_cancelar,
                    (d, boton) -> confirmarCancelacion(cita));
        } else if ("CONFIRMADA".equalsIgnoreCase(cita.estado)) {
            dialogo.setPositiveButton(R.string.cita_completar,
                    (d, boton) -> cambiarEstado(cita, "COMPLETADA"));
            dialogo.setNegativeButton(R.string.cita_cancelar,
                    (d, boton) -> confirmarCancelacion(cita));
        }
        dialogo.show();
    }

    @Override
    protected void alCrear() {
        // Las citas se agendan desde el sitio web, no desde la app.
    }

    private void confirmarCancelacion(final Cita cita) {
        UiUtils.confirmar(this, getString(R.string.cita_cancelar_titulo),
                getString(R.string.cita_cancelar_mensaje),
                () -> cambiarEstado(cita, "CANCELADA"));
    }

    private void cambiarEstado(final Cita cita, String estado) {
        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("estado", estado);
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        api.put("citas/" + cita.idCita + "/estado", cuerpo, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            if (error != null) {
                aviso(error);
                return;
            }
            aviso(getString(R.string.cita_estado_actualizado));
            cargar();
        });
    }
}
