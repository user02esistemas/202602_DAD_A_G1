package com.example.dad_movilbus;

import android.os.Bundle;

import com.example.dad_movilbus.databinding.ActivityEncomiendaFormBinding;
import com.example.dad_movilbus.model.Viaje;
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
 * Registro de una encomienda, con el mismo flujo que el formulario de
 * encomiendas.jsp: viaje programado, remitente, destinatario y paquete.
 */
public class EncomiendaFormActivity extends FormularioAdminActivity {

    private static final List<String> METODOS =
            Arrays.asList("EFECTIVO", "YAPE", "PLIN", "TARJETA", "TRANSFERENCIA");

    private ActivityEncomiendaFormBinding binding;
    private final List<Viaje> viajes = new ArrayList<>();
    private int idViajeElegido;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityEncomiendaFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        iniciarFormulario(binding.toolbar, getString(R.string.titulo_nueva_encomienda),
                binding.progreso);

        UiUtils.configurarDesplegable(binding.entradaMetodoPago, METODOS);
        binding.entradaMetodoPago.setText(METODOS.get(0), false);
        binding.entradaViaje.setOnItemClickListener(
                (padre, vista, posicion, id) -> elegirViaje(posicion));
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
                    opciones.add(viaje.titulo() + " · "
                            + Fechas.paraMostrar(viaje.fechaSalida) + " · " + viaje.placa);
                }
            }

            if (opciones.isEmpty()) {
                aviso(getString(R.string.venta_sin_viajes));
                return;
            }
            UiUtils.configurarDesplegable(binding.entradaViaje, opciones);
        });
    }

    private void elegirViaje(int posicion) {
        if (posicion < 0 || posicion >= viajes.size()) {
            return;
        }
        idViajeElegido = viajes.get(posicion).idViaje;
        binding.campoViaje.setError(null);
    }

    private void guardar() {
        UiUtils.limpiarErrores(binding.campoViaje, binding.campoDniRemitente,
                binding.campoNombreRemitente, binding.campoApellidoRemitente,
                binding.campoDniDestinatario, binding.campoNombreDestinatario,
                binding.campoApellidoDestinatario, binding.campoDescripcion,
                binding.campoPeso, binding.campoPrecioEnvio);

        String dniRemitente = UiUtils.texto(binding.entradaDniRemitente);
        String nombreRemitente = UiUtils.texto(binding.entradaNombreRemitente);
        String apellidoRemitente = UiUtils.texto(binding.entradaApellidoRemitente);
        String dniDestinatario = UiUtils.texto(binding.entradaDniDestinatario);
        String nombreDestinatario = UiUtils.texto(binding.entradaNombreDestinatario);
        String apellidoDestinatario = UiUtils.texto(binding.entradaApellidoDestinatario);
        String descripcion = UiUtils.texto(binding.entradaDescripcion);

        boolean valido = true;
        if (idViajeElegido <= 0) {
            UiUtils.marcarError(binding.campoViaje, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (!dniRemitente.matches("\\d{8}")) {
            UiUtils.marcarError(binding.campoDniRemitente, getString(R.string.validacion_dni));
            valido = false;
        }
        if (nombreRemitente.isEmpty()) {
            UiUtils.marcarError(binding.campoNombreRemitente, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (apellidoRemitente.isEmpty()) {
            UiUtils.marcarError(binding.campoApellidoRemitente, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (!dniDestinatario.matches("\\d{8}")) {
            UiUtils.marcarError(binding.campoDniDestinatario, getString(R.string.validacion_dni));
            valido = false;
        }
        if (nombreDestinatario.isEmpty()) {
            UiUtils.marcarError(binding.campoNombreDestinatario, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (apellidoDestinatario.isEmpty()) {
            UiUtils.marcarError(binding.campoApellidoDestinatario, getString(R.string.validacion_obligatorio));
            valido = false;
        }
        if (descripcion.isEmpty()) {
            UiUtils.marcarError(binding.campoDescripcion, getString(R.string.validacion_obligatorio));
            valido = false;
        }

        double peso = numero(binding.entradaPeso);
        if (peso <= 0) {
            UiUtils.marcarError(binding.campoPeso, getString(R.string.encomienda_peso_invalido));
            valido = false;
        }
        double precio = numero(binding.entradaPrecioEnvio);
        if (precio <= 0) {
            UiUtils.marcarError(binding.campoPrecioEnvio, getString(R.string.encomienda_precio_invalido));
            valido = false;
        }

        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            JSONObject remitente = new JSONObject();
            remitente.put("dni", dniRemitente);
            remitente.put("nombre", nombreRemitente);
            remitente.put("apellido", apellidoRemitente);

            JSONObject destinatario = new JSONObject();
            destinatario.put("dni", dniDestinatario);
            destinatario.put("nombre", nombreDestinatario);
            destinatario.put("apellido", apellidoDestinatario);

            cuerpo.put("id_viaje", idViajeElegido);
            cuerpo.put("descripcion", descripcion);
            cuerpo.put("peso_kg", peso);
            cuerpo.put("precio_envio", precio);
            cuerpo.put("metodo_pago", UiUtils.texto(binding.entradaMetodoPago));
            cuerpo.put("remitente", remitente);
            cuerpo.put("destinatario", destinatario);
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        cargando(true, binding.botonGuardar);
        api.post("encomiendas", cuerpo, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null) {
                aviso(error);
                return;
            }

            int idEncomienda = 0;
            JSONObject creada = respuesta == null ? null : respuesta.optJSONObject("encomienda");
            if (creada != null) {
                idEncomienda = creada.optInt("id_encomienda");
            }
            confirmarExito(idEncomienda > 0
                    ? getString(R.string.encomienda_registrada, idEncomienda)
                    : getString(R.string.mensaje_guardado));
        });
    }

    /** Lee el campo como número y devuelve 0 si no es válido. */
    private double numero(android.widget.TextView campo) {
        String texto = UiUtils.texto(campo).replace(",", ".");
        try {
            return Double.parseDouble(texto);
        } catch (NumberFormatException error) {
            return 0;
        }
    }
}
