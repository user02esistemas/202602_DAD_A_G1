package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;

import com.example.dad_movilbus.databinding.ActivityRutaFormBinding;
import com.example.dad_movilbus.model.Ciudad;
import com.example.dad_movilbus.model.Ruta;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Alta y edición de rutas comerciales. */
public class RutaFormActivity extends FormularioAdminActivity {

    public static final String EXTRA_ID = "id_ruta";

    private static final List<String> ESTADOS = Arrays.asList("ACTIVO", "INACTIVO");

    private ActivityRutaFormBinding binding;
    private final List<Ciudad> ciudades = new ArrayList<>();
    private boolean editando;
    private int idRuta;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityRutaFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        idRuta = getIntent().getIntExtra(EXTRA_ID, 0);
        editando = idRuta > 0;

        iniciarFormulario(binding.toolbar,
                getString(editando ? R.string.titulo_editar_ruta : R.string.titulo_nueva_ruta),
                binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaEstado, ESTADOS);
        binding.entradaEstado.setText(ESTADOS.get(0), false);

        if (editando) {
            binding.botonGuardar.setText(R.string.accion_actualizar);
            binding.campoEstado.setVisibility(View.VISIBLE);
            binding.botonEliminar.setVisibility(View.VISIBLE);
        }

        binding.botonGuardar.setOnClickListener(v -> guardar());
        binding.botonEliminar.setOnClickListener(v -> eliminar());

        cargarCiudades();
    }

    private void cargarCiudades() {
        cargando(true, binding.botonGuardar);
        api.get("ciudades?solo_activas=1", (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONArray arreglo = respuesta.optJSONArray("ciudades");
            List<String> nombres = new ArrayList<>();
            ciudades.clear();
            if (arreglo != null) {
                for (int i = 0; i < arreglo.length(); i++) {
                    JSONObject objeto = arreglo.optJSONObject(i);
                    if (objeto == null) {
                        continue;
                    }
                    Ciudad ciudad = Ciudad.desdeJson(objeto);
                    ciudades.add(ciudad);
                    nombres.add(ciudad.nombre);
                }
            }
            UiUtils.configurarDesplegable(binding.entradaOrigen, nombres);
            UiUtils.configurarDesplegable(binding.entradaDestino, nombres);

            if (editando) {
                cargarRuta();
            }
        });
    }

    private void cargarRuta() {
        cargando(true, binding.botonGuardar);
        api.get("rutas/" + idRuta, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }
            JSONObject objeto = respuesta.optJSONObject("ruta");
            if (objeto == null) {
                aviso(getString(R.string.error_generico));
                return;
            }
            Ruta ruta = Ruta.desdeJson(objeto);
            seleccionarCiudad(binding.entradaOrigen, ruta.idOrigen);
            seleccionarCiudad(binding.entradaDestino, ruta.idDestino);
            binding.entradaDuracion.setText(String.valueOf(ruta.duracionHoras));
            binding.entradaPrecio.setText(String.valueOf(ruta.precioBase));
            binding.entradaEstado.setText(ruta.estado, false);
        });
    }

    private void seleccionarCiudad(android.widget.AutoCompleteTextView campo, int idCiudad) {
        for (Ciudad ciudad : ciudades) {
            if (ciudad.idCiudad == idCiudad) {
                campo.setText(ciudad.nombre, false);
                return;
            }
        }
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoOrigen, binding.campoDestino,
                binding.campoDuracion, binding.campoPrecio);

        int idOrigen = ciudadSeleccionada(UiUtils.texto(binding.entradaOrigen));
        int idDestino = ciudadSeleccionada(UiUtils.texto(binding.entradaDestino));
        double duracion = decimal(UiUtils.texto(binding.entradaDuracion));
        double precio = decimal(UiUtils.texto(binding.entradaPrecio));

        boolean valido = true;
        if (idOrigen <= 0) {
            UiUtils.marcarError(binding.campoOrigen, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (idDestino <= 0) {
            UiUtils.marcarError(binding.campoDestino, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (idOrigen > 0 && idOrigen == idDestino) {
            UiUtils.marcarError(binding.campoDestino,
                    getString(R.string.validacion_rutas_iguales));
            valido = false;
        }
        if (duracion <= 0) {
            UiUtils.marcarError(binding.campoDuracion, getString(R.string.validacion_numero));
            valido = false;
        }
        if (precio < 0) {
            UiUtils.marcarError(binding.campoPrecio, getString(R.string.validacion_numero));
            valido = false;
        }
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("id_origen", idOrigen);
            cuerpo.put("id_destino", idDestino);
            cuerpo.put("duracion_horas", duracion);
            cuerpo.put("precio_base", precio);
            if (editando) {
                cuerpo.put("estado", UiUtils.texto(binding.entradaEstado));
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
            confirmarExito(getString(R.string.mensaje_guardado));
        };

        if (editando) {
            api.put("rutas/" + idRuta, cuerpo, respuesta);
        } else {
            api.post("rutas", cuerpo, respuesta);
        }
    }

    private void eliminar() {
        UiUtils.confirmar(this, getString(R.string.confirmar_baja_titulo),
                getString(R.string.confirmar_baja_mensaje), () -> {
                    cargando(true, binding.botonGuardar);
                    api.delete("rutas/" + idRuta, (respuesta, error) -> {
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

    private int ciudadSeleccionada(String nombre) {
        for (Ciudad ciudad : ciudades) {
            if (ciudad.nombre.equalsIgnoreCase(nombre)) {
                return ciudad.idCiudad;
            }
        }
        return 0;
    }

    private double decimal(String valor) {
        try {
            return Double.parseDouble(valor.replace(',', '.'));
        } catch (NumberFormatException error) {
            return -1;
        }
    }
}
