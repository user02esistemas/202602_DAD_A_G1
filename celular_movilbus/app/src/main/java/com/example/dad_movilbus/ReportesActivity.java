package com.example.dad_movilbus;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dad_movilbus.databinding.ActivityReportesBinding;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.util.Fechas;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Resumen del día: pasajes vendidos y encomiendas registradas. */
public class ReportesActivity extends AppCompatActivity {

    private ActivityReportesBinding binding;
    private ApiClient api;
    private boolean saliendo;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityReportesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        api = ApiClient.obtener(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.swipe.setColorSchemeResources(R.color.brand_primary);
        binding.swipe.setOnRefreshListener(this::cargar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (api == null) {
            return;
        }
        if (!api.getSesion().haySesion()) {
            irAlLogin();
            return;
        }
        cargar();
    }

    private void cargar() {
        binding.progreso.setVisibility(View.VISIBLE);
        binding.textoError.setVisibility(View.GONE);

        api.get("reportes/dia", (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            binding.progreso.setVisibility(View.GONE);
            binding.swipe.setRefreshing(false);

            if (error != null || respuesta == null) {
                if (!api.getSesion().haySesion()) {
                    irAlLogin();
                    return;
                }
                binding.textoError.setText(error != null ? error : getString(R.string.lista_error));
                binding.textoError.setVisibility(View.VISIBLE);
                return;
            }

            mostrar(respuesta);
        });
    }

    private void mostrar(JSONObject datos) {
        String fecha = datos.optString("fecha");
        binding.textoFecha.setText(getString(R.string.reporte_fecha, Fechas.paraMostrarFecha(fecha)));

        JSONObject ventas = datos.optJSONObject("ventas");
        int cantidad = ventas == null ? 0 : ventas.optInt("cantidad");
        int activos = ventas == null ? 0 : ventas.optInt("activos");
        int anulados = ventas == null ? 0 : ventas.optInt("anulados");
        double monto = ventas == null ? 0 : ventas.optDouble("monto");
        double anulado = ventas == null ? 0 : ventas.optDouble("monto_anulado");

        binding.montoVentas.setText(dinero(monto));
        binding.detalleVentas.setText(
                getString(R.string.reporte_ventas_detalle, cantidad, activos, anulados));
        if (anulado > 0) {
            binding.montoAnulado.setText(getString(R.string.reporte_monto_anulado, numero(anulado)));
            binding.montoAnulado.setVisibility(View.VISIBLE);
        } else {
            binding.montoAnulado.setVisibility(View.GONE);
        }
        binding.metodosVentas.setText(getString(R.string.reporte_metodos,
                metodos(ventas == null ? null : ventas.optJSONArray("por_metodo"))));

        JSONObject encomiendas = datos.optJSONObject("encomiendas");
        int registradas = encomiendas == null ? 0 : encomiendas.optInt("cantidad");
        int anuladas = encomiendas == null ? 0 : encomiendas.optInt("anuladas");
        binding.montoEncomiendas.setText(dinero(encomiendas == null ? 0 : encomiendas.optDouble("monto")));
        binding.detalleEncomiendas.setText(
                getString(R.string.reporte_encomiendas_detalle, registradas, anuladas));
        binding.estadosEncomiendas.setText(getString(R.string.reporte_estados,
                estados(encomiendas == null ? null : encomiendas.optJSONArray("por_estado"))));
        binding.metodosEncomiendas.setText(getString(R.string.reporte_metodos,
                metodos(encomiendas == null ? null : encomiendas.optJSONArray("por_metodo"))));
    }

    private String metodos(JSONArray arreglo) {
        if (arreglo == null || arreglo.length() == 0) {
            return getString(R.string.reporte_sin_metodos);
        }
        List<String> partes = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject item = arreglo.optJSONObject(i);
            if (item == null) {
                continue;
            }
            partes.add(getString(R.string.reporte_metodo_item,
                    item.optString("metodo_pago"),
                    numero(item.optDouble("monto")),
                    item.optInt("cantidad")));
        }
        return TextUtils.join(" · ", partes);
    }

    private String estados(JSONArray arreglo) {
        if (arreglo == null || arreglo.length() == 0) {
            return getString(R.string.reporte_sin_movimientos);
        }
        List<String> partes = new ArrayList<>();
        for (int i = 0; i < arreglo.length(); i++) {
            JSONObject item = arreglo.optJSONObject(i);
            if (item == null) {
                continue;
            }
            partes.add(getString(R.string.reporte_estado_item,
                    item.optString("estado"),
                    item.optInt("cantidad"),
                    numero(item.optDouble("monto"))));
        }
        return TextUtils.join(" · ", partes);
    }

    private String dinero(double monto) {
        return String.format(Locale.getDefault(), "S/ %.2f", monto);
    }

    private String numero(double monto) {
        return String.format(Locale.getDefault(), "%.2f", monto);
    }

    private void irAlLogin() {
        if (saliendo) {
            return;
        }
        saliendo = true;
        Intent intencion = new Intent(this, LoginActivity.class);
        intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intencion);
        finish();
    }
}
