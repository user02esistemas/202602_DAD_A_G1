package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.databinding.ActivityConductorFormBinding;
import com.example.dad_movilbus.model.Conductor;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;

/** Alta y edición de conductores. */
public class ConductorFormActivity extends FormularioAdminActivity {

    public static final String EXTRA_ID = "id_conductor";

    private static final List<String> ESTADOS = Arrays.asList("DISPONIBLE", "ASIGNADO", "INACTIVO");

    private ActivityConductorFormBinding binding;
    private boolean editando;
    private int idConductor;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityConductorFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        idConductor = getIntent().getIntExtra(EXTRA_ID, 0);
        editando = idConductor > 0;

        iniciarFormulario(binding.toolbar,
                getString(editando ? R.string.titulo_editar_conductor : R.string.titulo_nuevo_conductor),
                binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaEstado, ESTADOS);
        binding.entradaEstado.setText(ESTADOS.get(0), false);

        if (editando) {
            binding.botonGuardar.setText(R.string.accion_actualizar);
            binding.botonEliminar.setVisibility(View.VISIBLE);
            cargarConductor();
        }

        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonEliminar.setOnClickListener(v -> eliminar());
    }

    private void cargarConductor() {
        cargando(true, binding.botonGuardar);
        api.get("conductores/" + idConductor, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }
            JSONObject objeto = respuesta.optJSONObject("conductor");
            if (objeto == null) {
                aviso(getString(R.string.error_generico));
                return;
            }
            Conductor conductor = Conductor.desdeJson(objeto);
            binding.entradaDni.setText(conductor.dni);
            binding.entradaNombre.setText(conductor.nombre);
            binding.entradaApellido.setText(conductor.apellido);
            binding.entradaLicencia.setText(conductor.nroLicencia);
            binding.entradaEstado.setText(conductor.estado, false);
        });
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoDni, binding.campoNombre, binding.campoApellido,
                binding.campoLicencia);

        String dni = UiUtils.texto(binding.entradaDni);
        String nombre = UiUtils.texto(binding.entradaNombre);
        String apellido = UiUtils.texto(binding.entradaApellido);
        String licencia = UiUtils.texto(binding.entradaLicencia);

        boolean valido = true;
        if (!dni.matches("\\d{8}")) {
            UiUtils.marcarError(binding.campoDni, getString(R.string.validacion_dni));
            valido = false;
        }
        if (nombre.isEmpty()) {
            UiUtils.marcarError(binding.campoNombre, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (apellido.isEmpty()) {
            UiUtils.marcarError(binding.campoApellido, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (licencia.isEmpty()) {
            UiUtils.marcarError(binding.campoLicencia, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("dni", dni);
            cuerpo.put("nombre", nombre);
            cuerpo.put("apellido", apellido);
            cuerpo.put("nro_licencia", licencia);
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
            api.put("conductores/" + idConductor, cuerpo, respuesta);
        } else {
            api.post("conductores", cuerpo, respuesta);
        }
    }

    private void eliminar() {
        UiUtils.confirmar(this, getString(R.string.confirmar_baja_titulo),
                getString(R.string.confirmar_baja_mensaje), () -> {
                    cargando(true, binding.botonGuardar);
                    api.delete("conductores/" + idConductor, (respuesta, error) -> {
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
