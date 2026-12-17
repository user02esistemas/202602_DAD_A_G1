package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.databinding.ActivityCiudadFormBinding;
import com.example.dad_movilbus.model.Ciudad;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;

/** Alta y edición de ciudades. */
public class CiudadFormActivity extends FormularioAdminActivity {

    public static final String EXTRA_ID = "id_ciudad";

    private static final List<String> ESTADOS = Arrays.asList("ACTIVO", "INACTIVO");

    private ActivityCiudadFormBinding binding;
    private boolean editando;
    private int idCiudad;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityCiudadFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        idCiudad = getIntent().getIntExtra(EXTRA_ID, 0);
        editando = idCiudad > 0;

        iniciarFormulario(binding.toolbar,
                getString(editando ? R.string.titulo_editar_ciudad : R.string.titulo_nueva_ciudad),
                binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaEstado, ESTADOS);
        binding.entradaEstado.setText(ESTADOS.get(0), false);

        if (editando) {
            binding.botonGuardar.setText(R.string.accion_actualizar);
            binding.botonEliminar.setVisibility(View.VISIBLE);
            cargarCiudad();
        }

        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonEliminar.setOnClickListener(v -> eliminar());
    }

    private void cargarCiudad() {
        cargando(true, binding.botonGuardar);
        api.get("ciudades/" + idCiudad, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }
            JSONObject objeto = respuesta.optJSONObject("ciudad");
            if (objeto == null) {
                aviso(getString(R.string.error_generico));
                return;
            }
            Ciudad ciudad = Ciudad.desdeJson(objeto);
            binding.entradaNombre.setText(ciudad.nombre);
            binding.entradaDepartamento.setText(ciudad.departamento);
            binding.entradaEstado.setText(ciudad.estado, false);
        });
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoNombre, binding.campoDepartamento);

        String nombre = UiUtils.texto(binding.entradaNombre);
        String departamento = UiUtils.texto(binding.entradaDepartamento);

        boolean valido = true;
        if (nombre.isEmpty()) {
            UiUtils.marcarError(binding.campoNombre, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (departamento.isEmpty()) {
            UiUtils.marcarError(binding.campoDepartamento,
                    getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("nombre", nombre);
            cuerpo.put("departamento", departamento);
            cuerpo.put("estado", UiUtils.texto(binding.entradaEstado));
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        cargando(true, binding.botonGuardar);
        ApiClient.Callback respuesta = (datos, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null) {
                aviso(error);
                return;
            }
            confirmarExito(getString(R.string.mensaje_guardado));
        };

        if (editando) {
            api.put("ciudades/" + idCiudad, cuerpo, respuesta);
        } else {
            api.post("ciudades", cuerpo, respuesta);
        }
    }

    private void eliminar() {
        UiUtils.confirmar(this, getString(R.string.confirmar_baja_titulo),
                getString(R.string.confirmar_baja_mensaje), () -> {
                    cargando(true, binding.botonGuardar);
                    api.delete("ciudades/" + idCiudad, (respuesta, error) -> {
                        if (isFinishing()) {
                            return;
                        }
                        cargando(false, binding.botonGuardar);
                        if (error != null) {
                            aviso(error);
                            return;
                        }
                        confirmarExito(getString(R.string.mensaje_baja));
                    });
                });
    }
}
