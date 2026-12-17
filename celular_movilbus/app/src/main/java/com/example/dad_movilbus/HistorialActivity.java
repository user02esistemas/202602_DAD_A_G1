package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.model.Venta;
import com.example.dad_movilbus.ui.Fila;
import com.example.dad_movilbus.ui.FiltroDialogo;
import com.example.dad_movilbus.ui.Filtros;
import com.example.dad_movilbus.ui.ListaAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Historial de ventas: el mismo listado que VentaServlet?accion=historial del web. */
public class HistorialActivity extends ListaAdminActivity {

    private static final List<String> ESTADOS = Arrays.asList("ACTIVO", "ANULADO");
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
        // En el historial solo se consulta y se anula; no se crean registros.
        binding.fab.setVisibility(View.GONE);

        binding.toolbar.inflateMenu(R.menu.menu_filtro);
        binding.toolbar.setOnMenuItemClickListener(item -> {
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
        return getString(R.string.titulo_historial_ventas);
    }

    @Override
    protected String rutaApi() {
        return "ventas";
    }

    @Override
    protected String claveLista() {
        return "ventas";
    }

    @Override
    protected List<Fila> convertir(JSONArray arreglo) {
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject objeto = arreglo.optJSONObject(i);
            if (objeto == null) {
                continue;
            }
            Venta venta = Venta.desdeJson(objeto);
            filas.add(new Fila(venta.titulo(), venta.subtitulo(), venta.estado, venta));
        }
        return filas;
    }

    @Override
    protected void alTocar(Fila fila) {
        final Venta venta = (Venta) fila.dato;

        MaterialAlertDialogBuilder dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.titulo_pasaje, venta.idPasaje))
                .setMessage(venta.detalle())
                .setNegativeButton(R.string.accion_cerrar, null);

        if ("ACTIVO".equalsIgnoreCase(venta.estado)) {
            dialogo.setPositiveButton(R.string.venta_anular,
                    (d, boton) -> confirmarAnulacion(venta));
        }
        dialogo.show();
    }

    private void confirmarAnulacion(Venta venta) {
        UiUtils.confirmar(this, getString(R.string.venta_anular_titulo),
                getString(R.string.venta_anular_mensaje), () -> {
                    api.post("ventas/" + venta.idPasaje + "/anular", new JSONObject(),
                            (respuesta, error) -> {
                                if (isFinishing()) {
                                    return;
                                }
                                if (error != null) {
                                    aviso(error);
                                    return;
                                }
                                aviso(getString(R.string.venta_anulada));
                                cargar();
                            });
                });
    }

    @Override
    protected void alCrear() {
        // El historial no emite pasajes: eso se hace desde "Vender Pasaje".
    }
}
