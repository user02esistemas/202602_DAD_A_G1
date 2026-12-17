package com.example.dad_movilbus;

import android.os.Bundle;

import com.example.dad_movilbus.databinding.ActivityVentaFormBinding;
import com.example.dad_movilbus.model.Venta;
import com.example.dad_movilbus.model.Viaje;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;
import com.example.dad_movilbus.util.Fechas;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Venta de un pasaje, como la página ventas.jsp del web: se elige un viaje
 * programado, un asiento libre (con su precio calculado) y los datos del pasajero.
 */
public class VentaFormActivity extends FormularioAdminActivity {

    private static final List<String> METODOS =
            Arrays.asList("EFECTIVO", "YAPE", "PLIN", "TARJETA", "TRANSFERENCIA");

    private ActivityVentaFormBinding binding;
    private final List<Viaje> viajes = new ArrayList<>();
    private final List<AsientoLibre> asientos = new ArrayList<>();
    private int idViajeElegido;
    private int asientoElegido;

    /** Asiento disponible del bus del viaje, con su precio final. */
    private static class AsientoLibre {
        final int numero;
        final double precio;

        AsientoLibre(int numero, double precio) {
            this.numero = numero;
            this.precio = precio;
        }
    }

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityVentaFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        iniciarFormulario(binding.toolbar, getString(R.string.titulo_vender_pasaje), binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaMetodoPago, METODOS);
        binding.entradaMetodoPago.setText(METODOS.get(0), false);
        binding.entradaAsiento.setEnabled(false);
        binding.textoPrecio.setText(getString(R.string.venta_precio, "0.00"));

        binding.entradaViaje.setOnItemClickListener(
                (padre, vista, posicion, id) -> cargarAsientos(posicion));
        binding.entradaAsiento.setOnItemClickListener(
                (padre, vista, posicion, id) -> elegirAsiento(posicion));
        binding.botonGuardar.setOnClickListener(v -> guardar());

        cargarViajes();
    }

    private void cargarViajes() {
        cargando(true, binding.botonGuardar);
        api.get("viajes", (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONArray arreglo = respuesta.optJSONArray("viajes");
            List<String> opciones = new ArrayList<>();
            viajes.clear();
            if (arreglo != null) {
                for (int i = 0; i < arreglo.length(); i++) {
                    JSONObject objeto = arreglo.optJSONObject(i);
                    if (objeto == null) {
                        continue;
                    }
                    Viaje viaje = Viaje.desdeJson(objeto);
                    if (!"PROGRAMADO".equalsIgnoreCase(viaje.estado)) {
                        continue;
                    }
                    viajes.add(viaje);
                    opciones.add(viaje.titulo() + " · " + Fechas.paraMostrar(viaje.fechaSalida)
                            + " · " + viaje.placa);
                }
            }

            if (opciones.isEmpty()) {
                aviso(getString(R.string.venta_sin_viajes));
                return;
            }
            UiUtils.configurarDesplegable(binding.entradaViaje, opciones);
        });
    }

    private void cargarAsientos(int posicion) {
        if (posicion < 0 || posicion >= viajes.size()) {
            return;
        }
        Viaje viaje = viajes.get(posicion);
        idViajeElegido = viaje.idViaje;
        asientoElegido = 0;
        asientos.clear();
        binding.entradaAsiento.setText("", false);
        binding.entradaAsiento.setEnabled(false);
        binding.campoViaje.setError(null);
        binding.textoPrecio.setText(getString(R.string.venta_precio, "0.00"));

        cargando(true, binding.botonGuardar);
        api.get("viajes/" + viaje.idViaje + "/asientos", (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null || respuesta == null) {
                aviso(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONArray arreglo = respuesta.optJSONArray("asientos");
            List<String> opciones = new ArrayList<>();
            if (arreglo != null) {
                for (int i = 0; i < arreglo.length(); i++) {
                    JSONObject objeto = arreglo.optJSONObject(i);
                    if (objeto == null || objeto.optBoolean("ocupado")) {
                        continue;
                    }
                    AsientoLibre asiento = new AsientoLibre(
                            objeto.optInt("numero_asiento"), objeto.optDouble("precio", 0));
                    asientos.add(asiento);
                    opciones.add(getString(R.string.venta_asiento_opcion,
                            asiento.numero, Venta.dinero(asiento.precio)));
                }
            }

            if (opciones.isEmpty()) {
                aviso(getString(R.string.venta_sin_asientos));
                return;
            }
            UiUtils.configurarDesplegable(binding.entradaAsiento, opciones);
            binding.entradaAsiento.setEnabled(true);
        });
    }

    private void elegirAsiento(int posicion) {
        if (posicion < 0 || posicion >= asientos.size()) {
            return;
        }
        AsientoLibre asiento = asientos.get(posicion);
        asientoElegido = asiento.numero;
        binding.campoAsiento.setError(null);
        binding.textoPrecio.setText(getString(R.string.venta_precio, Venta.dinero(asiento.precio)));
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoViaje, binding.campoAsiento, binding.campoDni,
                binding.campoNombre, binding.campoApellido);

        String dni = UiUtils.texto(binding.entradaDni);
        String nombre = UiUtils.texto(binding.entradaNombre);
        String apellido = UiUtils.texto(binding.entradaApellido);

        boolean valido = true;
        if (idViajeElegido <= 0) {
            UiUtils.marcarError(binding.campoViaje, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (asientoElegido <= 0) {
            UiUtils.marcarError(binding.campoAsiento, getString(R.string.validacion_selecciona));
            valido = false;
        }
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
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            JSONObject pasajero = new JSONObject();
            pasajero.put("dni", dni);
            pasajero.put("nombre", nombre);
            pasajero.put("apellido", apellido);
            pasajero.put("numero_asiento", asientoElegido);

            JSONArray pasajeros = new JSONArray();
            pasajeros.put(pasajero);

            cuerpo.put("id_viaje", idViajeElegido);
            cuerpo.put("metodo_pago", UiUtils.texto(binding.entradaMetodoPago));
            cuerpo.put("pasajeros", pasajeros);
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        cargando(true, binding.botonGuardar);
        api.post("ventas", cuerpo, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null) {
                aviso(error);
                return;
            }

            int idPasaje = 0;
            JSONArray ventas = respuesta == null ? null : respuesta.optJSONArray("ventas");
            if (ventas != null && ventas.length() > 0) {
                JSONObject creada = ventas.optJSONObject(0);
                if (creada != null) {
                    idPasaje = creada.optInt("id_pasaje");
                }
            }
            confirmarExito(idPasaje > 0
                    ? getString(R.string.venta_pasaje_emitido, idPasaje)
                    : getString(R.string.mensaje_guardado));
        });
    }
}
