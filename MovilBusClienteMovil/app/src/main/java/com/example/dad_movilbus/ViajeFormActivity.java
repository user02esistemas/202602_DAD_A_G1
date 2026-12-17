package com.example.dad_movilbus;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.dad_movilbus.databinding.ActivityViajeFormBinding;
import com.example.dad_movilbus.model.Bus;
import com.example.dad_movilbus.model.Conductor;
import com.example.dad_movilbus.model.Ruta;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.ui.FormularioAdminActivity;
import com.example.dad_movilbus.ui.UiUtils;
import com.example.dad_movilbus.util.Fechas;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Programa un viaje: ruta, bus, fecha/hora de salida y tripulación. */
public class ViajeFormActivity extends FormularioAdminActivity {

    private ActivityViajeFormBinding binding;
    private final List<Ruta> rutas = new ArrayList<>();
    private final List<Bus> buses = new ArrayList<>();
    private final List<Conductor> conductores = new ArrayList<>();
    private final List<MaterialCheckBox> casillas = new ArrayList<>();

    private int anio;
    private int mes;
    private int dia;
    private int hora = -1;
    private int minuto = -1;
    private String idsMarcados = "";

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityViajeFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        iniciarFormulario(binding.toolbar, getString(R.string.titulo_nuevo_viaje),
                binding.progreso);

        if (estadoGuardado != null) {
            anio = estadoGuardado.getInt("anio", 0);
            mes = estadoGuardado.getInt("mes", 0);
            dia = estadoGuardado.getInt("dia", 0);
            hora = estadoGuardado.getInt("hora", -1);
            minuto = estadoGuardado.getInt("minuto", -1);
            idsMarcados = estadoGuardado.getString("ids_marcados", "");
        }

        binding.botonFecha.setOnClickListener(v -> elegirFecha());
        binding.botonHora.setOnClickListener(v -> elegirHora());
        binding.botonGuardar.setOnClickListener(v -> guardar());

        actualizarEtiquetasFecha();
        cargarCatalogos();
    }

    @Override
    protected void onSaveInstanceState(Bundle salida) {
        super.onSaveInstanceState(salida);
        salida.putInt("anio", anio);
        salida.putInt("mes", mes);
        salida.putInt("dia", dia);
        salida.putInt("hora", hora);
        salida.putInt("minuto", minuto);

        StringBuilder marcados = new StringBuilder(",");
        for (MaterialCheckBox casilla : casillas) {
            if (casilla.isChecked()) {
                marcados.append(casilla.getTag()).append(",");
            }
        }
        salida.putString("ids_marcados", marcados.toString());
    }

    // ------------------------------------------------------------------ carga
    private void cargarCatalogos() {
        binding.progresoCarga.setVisibility(View.VISIBLE);
        binding.botonGuardar.setEnabled(false);

        api.get("rutas?solo_activas=1", (respuestaRutas, errorRutas) -> {
            if (isFinishing()) {
                return;
            }
            if (errorRutas != null || respuestaRutas == null) {
                finalizarCarga();
                aviso(errorRutas != null ? errorRutas : getString(R.string.error_generico));
                return;
            }

            JSONArray arregloRutas = respuestaRutas.optJSONArray("rutas");
            List<String> nombresRutas = new ArrayList<>();
            rutas.clear();
            if (arregloRutas != null) {
                for (int i = 0; i < arregloRutas.length(); i++) {
                    JSONObject objeto = arregloRutas.optJSONObject(i);
                    if (objeto == null) {
                        continue;
                    }
                    Ruta ruta = Ruta.desdeJson(objeto);
                    rutas.add(ruta);
                    nombresRutas.add(ruta.titulo());
                }
            }
            UiUtils.configurarDesplegable(binding.entradaRuta, nombresRutas);
            if (rutas.isEmpty()) {
                aviso(getString(R.string.viaje_sin_rutas));
            }

            api.get("buses", (respuestaBuses, errorBuses) -> {
                if (isFinishing()) {
                    return;
                }
                if (errorBuses != null || respuestaBuses == null) {
                    finalizarCarga();
                    aviso(errorBuses != null ? errorBuses : getString(R.string.error_generico));
                    return;
                }

                JSONArray arregloBuses = respuestaBuses.optJSONArray("buses");
                List<String> placas = new ArrayList<>();
                buses.clear();
                if (arregloBuses != null) {
                    for (int i = 0; i < arregloBuses.length(); i++) {
                        JSONObject objeto = arregloBuses.optJSONObject(i);
                        if (objeto == null) {
                            continue;
                        }
                        Bus bus = Bus.desdeJson(objeto);
                        buses.add(bus);
                        placas.add(bus.placa);
                    }
                }
                UiUtils.configurarDesplegable(binding.entradaBus, placas);
                if (buses.isEmpty()) {
                    aviso(getString(R.string.viaje_sin_buses));
                }

                api.get("conductores?disponibles=1", (respuestaConductores, errorConductores) -> {
                    if (isFinishing()) {
                        return;
                    }
                    finalizarCarga();
                    if (errorConductores != null || respuestaConductores == null) {
                        aviso(errorConductores != null
                                ? errorConductores : getString(R.string.error_generico));
                        return;
                    }

                    JSONArray arregloConductores = respuestaConductores.optJSONArray("conductores");
                    conductores.clear();
                    if (arregloConductores != null) {
                        for (int i = 0; i < arregloConductores.length(); i++) {
                            JSONObject objeto = arregloConductores.optJSONObject(i);
                            if (objeto == null) {
                                continue;
                            }
                            conductores.add(Conductor.desdeJson(objeto));
                        }
                    }
                    mostrarTripulacion();
                });
            });
        });
    }

    private void finalizarCarga() {
        binding.progresoCarga.setVisibility(View.GONE);
        binding.botonGuardar.setEnabled(true);
    }

    private void mostrarTripulacion() {
        binding.contenedorTripulacion.removeAllViews();
        casillas.clear();

        if (conductores.isEmpty()) {
            TextView texto = new TextView(this);
            texto.setText(R.string.viaje_sin_conductores);
            texto.setTextColor(ContextCompat.getColor(this, R.color.texto_secundario));
            binding.contenedorTripulacion.addView(texto);
            return;
        }

        for (Conductor conductor : conductores) {
            MaterialCheckBox casilla = new MaterialCheckBox(this);
            casilla.setText(conductor.nombreCompleto() + " · " + conductor.estado);
            casilla.setTag(conductor.idConductor);
            casilla.setChecked(idsMarcados.contains("," + conductor.idConductor + ","));
            binding.contenedorTripulacion.addView(casilla);
            casillas.add(casilla);
        }
    }

    // -------------------------------------------------------------- fecha/hora
    private void elegirFecha() {
        MaterialDatePicker<Long> selector = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.campo_fecha)
                .setSelection(fechaEnMillis())
                .build();
        selector.addOnPositiveButtonClickListener(valor -> {
            Calendar calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            calendario.setTimeInMillis(valor);
            anio = calendario.get(Calendar.YEAR);
            mes = calendario.get(Calendar.MONTH) + 1;
            dia = calendario.get(Calendar.DAY_OF_MONTH);
            actualizarEtiquetasFecha();
        });
        selector.show(getSupportFragmentManager(), "selector_fecha");
    }

    private long fechaEnMillis() {
        if (anio == 0 || mes == 0 || dia == 0) {
            return MaterialDatePicker.todayInUtcMilliseconds();
        }
        Calendar calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendario.clear();
        calendario.set(anio, mes - 1, dia);
        return calendario.getTimeInMillis();
    }

    private void elegirHora() {
        MaterialTimePicker selector = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hora < 0 ? 8 : hora)
                .setMinute(minuto < 0 ? 0 : minuto)
                .setTitleText(R.string.campo_hora)
                .build();
        selector.addOnPositiveButtonClickListener(dialogo -> {
            hora = selector.getHour();
            minuto = selector.getMinute();
            actualizarEtiquetasFecha();
        });
        selector.show(getSupportFragmentManager(), "selector_hora");
    }

    private void actualizarEtiquetasFecha() {
        Locale locale = Locale.getDefault();
        if (anio == 0) {
            binding.botonFecha.setText(R.string.campo_fecha);
        } else {
            binding.botonFecha.setText(getString(R.string.accion_elegir_fecha,
                    String.format(locale, "%02d/%02d/%04d", dia, mes, anio)));
        }

        if (hora < 0) {
            binding.botonHora.setText(R.string.campo_hora);
        } else {
            binding.botonHora.setText(getString(R.string.accion_elegir_hora,
                    String.format(locale, "%02d:%02d", hora, minuto)));
        }
    }

    // ----------------------------------------------------------------- guardar
    private void guardar() {
        UiUtils.limpiarErrores(binding.campoRuta, binding.campoBus);

        int idRuta = rutaSeleccionada();
        int idBus = busSeleccionado();
        JSONArray seleccionados = new JSONArray();
        for (MaterialCheckBox casilla : casillas) {
            if (casilla.isChecked()) {
                seleccionados.put((int) casilla.getTag());
            }
        }

        boolean valido = true;
        if (anio == 0 || hora < 0) {
            aviso(getString(R.string.validacion_fecha));
            valido = false;
        }
        if (idRuta <= 0) {
            UiUtils.marcarError(binding.campoRuta, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (idBus <= 0) {
            UiUtils.marcarError(binding.campoBus, getString(R.string.validacion_selecciona));
            valido = false;
        }
        if (seleccionados.length() == 0) {
            aviso(getString(R.string.validacion_tripulacion));
            valido = false;
        }
        if (!valido) {
            return;
        }

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("id_ruta", idRuta);
            cuerpo.put("id_bus", idBus);
            cuerpo.put("fecha_hora_salida", Fechas.paraApi(anio, mes, dia, hora, minuto));
            cuerpo.put("conductores", seleccionados);
        } catch (JSONException error) {
            aviso(getString(R.string.error_generico));
            return;
        }

        cargando(true, binding.botonGuardar);
        api.post("viajes", cuerpo, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            cargando(false, binding.botonGuardar);
            if (error != null) {
                aviso(error);
                return;
            }
            confirmarExito(getString(R.string.mensaje_viaje_creado));
        });
    }

    private int rutaSeleccionada() {
        String elegida = UiUtils.texto(binding.entradaRuta);
        for (Ruta ruta : rutas) {
            if (ruta.titulo().equalsIgnoreCase(elegida)) {
                return ruta.idRuta;
            }
        }
        return 0;
    }

    private int busSeleccionado() {
        String elegido = UiUtils.texto(binding.entradaBus);
        for (Bus bus : buses) {
            if (bus.placa.equalsIgnoreCase(elegido)) {
                return bus.idBus;
            }
        }
        return 0;
    }
}
