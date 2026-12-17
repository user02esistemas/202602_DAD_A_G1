package com.example.dad_movilbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.model.Encomienda;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.FiltroDialogo;
import com.example.dad_movilbus.ui.Filtros;
import com.example.dad_movilbus.ui.ListaAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Módulo de Encomiendas, como encomiendas.jsp del web: registro y seguimiento
 * de envíos, con las citas agendadas en una pantalla aparte.
 */
public class EncomiendasActivity extends ListaAdminActivity {

    private static final List<String> ESTADOS =
            Arrays.asList("REGISTRADO", "EN VIAJE", "ENTREGADO", "ANULADO");
    private static final String CLAVE_DNI = "dniFiltro";
    private static final String CLAVE_ESTADO = "estadoFiltro";

    private final Filtros filtros = new Filtros();

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        if (estadoGuardado != null) {
            filtros.setDni(estadoGuardado.getString(CLAVE_DNI));
            filtros.setEstado(estadoGuardado.getString(CLAVE_ESTADO));
        }
        // En el web también el vendedor registra encomiendas (solo el admin ve los demás módulos).
        binding.fab.setVisibility(View.VISIBLE);
        binding.toolbar.inflateMenu(R.menu.menu_encomiendas);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.accion_citas) {
                startActivity(new Intent(this, CitasActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.accion_filtrar) {
                abrirFiltro();
                return true;
            }
            return false;
        });
        actualizarSubtitulo();
    }

    @Override
    protected String consulta() {
        return filtros.consulta();
    }

    @Override
    protected boolean hayFiltro() {
        return filtros.activo();
    }

    private void abrirFiltro() {
        FiltroDialogo.mostrar(this, ESTADOS, filtros, () -> {
            actualizarSubtitulo();
            cargar();
        });
    }

    private void actualizarSubtitulo() {
        binding.toolbar.setSubtitle(filtros.activo() ? filtros.resumen(this) : null);
    }

    @Override
    protected void onSaveInstanceState(Bundle salida) {
        super.onSaveInstanceState(salida);
        salida.putString(CLAVE_DNI, filtros.getDni());
        salida.putString(CLAVE_ESTADO, filtros.getEstado());
    }

    @Override
    protected String titulo() {
        return getString(R.string.titulo_encomiendas);
    }

    @Override
    protected String rutaApi() {
        return "encomiendas";
    }

    @Override
    protected String claveLista() {
        return "encomiendas";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Encomienda encomienda = Encomienda.desdeJson(objeto);
            filas.add(new Fila(encomienda.titulo(), encomienda.subtitulo(),
                    encomienda.estado, encomienda));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        final Encomienda encomienda = (Encomienda) fila.dato;
        // Solo dos acciones por diálogo (avanzar o anular); se cierra tocando fuera
        // o con el botón atrás, para que no se apilen tres botones en vertical.
        MaterialAlertDialogBuilder dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.encomienda_etiqueta, encomienda.idEncomienda))
                .setMessage(encomienda.detalle());

        if ("REGISTRADO".equalsIgnoreCase(encomienda.estado)) {
            dialogo.setPositiveButton(R.string.encomienda_marcar_viaje,
                    (d, boton) -> cambiarEstado(encomienda, "EN VIAJE"));
            dialogo.setNegativeButton(R.string.encomienda_anular,
                    (d, boton) -> confirmarAnulacion(encomienda));
        } else if ("EN VIAJE".equalsIgnoreCase(encomienda.estado)) {
            dialogo.setPositiveButton(R.string.encomienda_marcar_entregado,
                    (d, boton) -> cambiarEstado(encomienda, "ENTREGADO"));
            dialogo.setNegativeButton(R.string.encomienda_anular,
                    (d, boton) -> confirmarAnulacion(encomienda));
        }
        dialogo.show();
    }

    @Override
    protected void alCrear() {
        startActivity(new Intent(this, EncomiendaFormActivity.class));
    }

    private void confirmarAnulacion(final Encomienda encomienda) {
        UiUtils.confirmar(this, getString(R.string.encomienda_anular_titulo),
                getString(R.string.encomienda_anular_mensaje),
                () -> cambiarEstado(encomienda, "ANULADO"));
    }

    private void cambiarEstado(final Encomienda encomienda, String estado) {
        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("estado", estado);
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        api.put("encomiendas/" + encomienda.idEncomienda + "/estado", cuerpo,
                (respuesta, error) -> {
                    if (isFinishing()) {
                        return;
                    }
                    if (error != null) {
                        aviso(error);
                        return;
                    }
                    aviso(getString(R.string.encomienda_estado_actualizado));
                    cargar();
                });
    }
}
