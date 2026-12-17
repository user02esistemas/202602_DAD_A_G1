package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.databinding.ActivityBusFormBinding;
import com.example.dad_movilbus.model.Bus;
import com.example.dad_movilbus.model.Servicio;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Alta y edición de buses. Al crearlo, la API genera la matriz de asientos. */
public class BusFormActivity extends FormularioAdminActivity {

    public static final String EXTRA_ID = "id_bus";

    private static final List<String> CAPACIDADES = Arrays.asList(
            "12", "15", "20", "25", "28", "32", "37", "40", "43", "45", "48", "50", "60");
    private static final List<String> PISOS = Arrays.asList("1 piso", "2 pisos");
    private static final List<String> ESTADOS = Arrays.asList("ACTIVO", "MANTENIMIENTO", "INACTIVO");

    private ActivityBusFormBinding binding;
    private final List<Servicio> servicios = new ArrayList<>();
    private boolean editando;
    private int idBus;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityBusFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        idBus = getIntent().getIntExtra(EXTRA_ID, 0);
        editando = idBus > 0;

        iniciarFormulario(binding.toolbar,
                getString(editando ? R.string.titulo_editar_bus : R.string.titulo_nuevo_bus),
                binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaCapacidad, CAPACIDADES);
        UiUtils.configurarDesplegable(binding.entradaPisos, PISOS);
        UiUtils.configurarDesplegable(binding.entradaEstado, ESTADOS);

        if (editando) {
            binding.botonGuardar.setText(R.string.accion_actualizar);
            binding.campoEstado.setVisibility(View.VISIBLE);
            binding.ayudaBus.setVisibility(View.VISIBLE);
            binding.botonEliminar.setVisibility(View.VISIBLE);
            // La capacidad y el servicio ya generaron asientos: no se pueden cambiar.
            for (View campo : new View[]{
                    binding.campoCapacidad, binding.entradaCapacidad,
                    binding.campoPisos, binding.entradaPisos,
                    binding.campoServicio, binding.entradaServicio}) {
                campo.setEnabled(false);
            }
        } else {
            binding.entradaEstado.setText(ESTADOS.get(0), false);
        }

        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonEliminar.setOnClickListener(v -> eliminar());

        cargarServicios();
    }

    private void cargarServicios() {
        api.get("servicios", (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONArray arreglo = respuesta.optJSONArray("servicios");
            List<String> nombres = new ArrayList<>();
            servicios.clear();
            if (arreglo != null) {
                for (int i = 0; i < arreglo.length(); i++) {
                    JSONObject objeto = arreglo.optJSONObject(i);
                    if (objeto == null) {
                        continue;
                    }
                    Servicio servicio = Servicio.desdeJson(objeto);
                    servicios.add(servicio);
                    nombres.add(servicio.nombre);
                }
            }
            UiUtils.configurarDesplegable(binding.entradaServicio, nombres);

            if (editando) {
                cargarBus();
            }
        });
    }

    private void cargarBus() {
        cargando(true, binding.botonGuardar);
        api.get("buses/" + idBus, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONObject objeto = respuesta.optJSONObject("bus");
            if (objeto == null) {
                aviso(getString(R.string.error_generico));
                return;
            }

            Bus bus = Bus.desdeJson(objeto);
            binding.entradaPlaca.setText(bus.placa);
            binding.entradaMarca.setText(bus.marca);
            binding.entradaModelo.setText(bus.modelo);
            binding.entradaCapacidad.setText(String.valueOf(bus.capacidadAsientos), false);
            binding.entradaPisos.setText(
                    bus.cantidadPisos == 1 ? PISOS.get(0) : PISOS.get(1), false);
            binding.entradaEstado.setText(bus.estado, false);
            for (Servicio servicio : servicios) {
                if (servicio.idServicio == bus.idServicio) {
                    binding.entradaServicio.setText(servicio.nombre, false);
                    break;
                }
            }
        });
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoPlaca, binding.campoMarca, binding.campoModelo,
                binding.campoCapacidad, binding.campoPisos, binding.campoServicio);

        String placa = UiUtils.texto(binding.entradaPlaca).toUpperCase(Locale.ROOT);
        String marca = UiUtils.texto(binding.entradaMarca);
        String modelo = UiUtils.texto(binding.entradaModelo);
        int capacidad = numero(UiUtils.texto(binding.entradaCapacidad));
        int pisos = UiUtils.texto(binding.entradaPisos).startsWith("2") ? 2 : 1;
        int idServicio = servicioSeleccionado();

        boolean valido = true;
        if (placa.isEmpty()) {
            UiUtils.marcarError(binding.campoPlaca, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (marca.isEmpty()) {
            UiUtils.marcarError(binding.campoMarca, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (modelo.isEmpty()) {
            UiUtils.marcarError(binding.campoModelo, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (!editando && capacidad <= 0) {
            UiUtils.marcarError(binding.campoCapacidad, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (!editando && idServicio <= 0) {
            UiUtils.marcarError(binding.campoServicio, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("placa", placa);
            cuerpo.put("marca", marca);
            cuerpo.put("modelo", modelo);
            if (editando) {
                cuerpo.put("estado", UiUtils.texto(binding.entradaEstado));
            } else {
                cuerpo.put("capacidad_asientos", capacidad);
                cuerpo.put("cantidad_pisos", pisos);
                cuerpo.put("id_servicio", idServicio);
            }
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
            confirmarExito(getString(
                    editando ? R.string.mensaje_guardado : R.string.mensaje_bus_creado));
        };

        if (editando) {
            api.put("buses/" + idBus, cuerpo, respuesta);
        } else {
            api.post("buses", cuerpo, respuesta);
        }
    }

    private void eliminar() {
        UiUtils.confirmar(this, getString(R.string.confirmar_baja_titulo),
                getString(R.string.confirmar_baja_mensaje), () -> {
                    cargando(true, binding.botonGuardar);
                    api.delete("buses/" + idBus, (respuesta, error) -> {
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

    private int servicioSeleccionado() {
        String elegido = UiUtils.texto(binding.entradaServicio);
        for (Servicio servicio : servicios) {
            if (servicio.nombre.equalsIgnoreCase(elegido)) {
                return servicio.idServicio;
            }
        }
        return 0;
    }

    private int numero(String valor) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException error) {
            return 0;
        }
    }
}
