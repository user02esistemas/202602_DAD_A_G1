package com.example.dad_movilbus.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.dad_movilbus.LoginActivity;
import com.example.dad_movilbus.R;
import com.example.dad_movilbus.databinding.ActivityAdminListBinding;
import com.example.dad_movilbus.net.ApiClient;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * Base de las listas administrativas (buses, conductores, ciudades, rutas y viajes).
 * Cada módulo solo define de dónde lee, cómo convierte el JSON en tarjetas y qué
 * hace al crear o tocar un registro.
 */
public abstract class ListaAdminActivity extends AppCompatActivity {

    protected ActivityAdminListBinding binding;
    protected ApiClient api;

    private FilaAdapter adaptador;
    private boolean saliendo;

    protected abstract String titulo();

    protected abstract String rutaApi();

    protected abstract String claveLista();

    protected abstract List<Fila> convertir(JSONArray arreglo);

    protected abstract void alTocar(Fila fila);

    protected abstract void alCrear();

    /** Filtros que se agregan a la ruta, por ejemplo "?dni=12345678&estado=ACTIVO". */
    protected String consulta() {
        return "";
    }

    /** Indica si la lista está mostrando un subconjunto filtrado. */
    protected boolean hayFiltro() {
        return !consulta().isEmpty();
    }

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityAdminListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setTitle(titulo());
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        api = ApiClient.obtener(this);
        adaptador = new FilaAdapter(this::alTocar);
        binding.lista.setLayoutManager(new GridLayoutManager(
                this, getResources().getInteger(R.integer.columnas_lista)));
        binding.lista.setAdapter(adaptador);
        binding.swipe.setOnRefreshListener(this::cargar);
        binding.fab.setOnClickListener(v -> alCrear());

        // Los vendedores pueden consultar, pero solo el administrador registra cambios.
        binding.fab.setVisibility(api.getSesion().esAdministrador() ? View.VISIBLE : View.GONE);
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

    /** Vuelve a pedir la lista a la API (también al deslizar hacia abajo). */
    protected void cargar() {
        binding.progreso.setVisibility(View.VISIBLE);
        binding.textoVacio.setVisibility(View.GONE);

        api.get(rutaApi() + consulta(), (respuesta, error) -> {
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
                adaptador.setFilas(new ArrayList<>());
                binding.textoVacio.setText(error != null ? error : getString(R.string.lista_error));
                binding.textoVacio.setVisibility(View.VISIBLE);
                return;
            }

            JSONArray arreglo = respuesta.optJSONArray(claveLista());
            List<Fila> filas = convertir(arreglo == null ? new JSONArray() : arreglo);
            adaptador.setFilas(filas);
            binding.textoVacio.setText(hayFiltro()
                    ? R.string.lista_sin_coincidencias : R.string.lista_vacia);
            binding.textoVacio.setVisibility(filas.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    protected void aviso(String mensaje) {
        UiUtils.mostrarMensaje(binding.getRoot(), mensaje);
    }

    protected void irAlLogin() {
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
