package com.example.dad_movilbus.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.dad_movilbus.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;

/** Utilidades de interfaz reutilizadas por todas las pantallas administrativas. */
public final class UiUtils {

    private UiUtils() {
    }

    /** Pinta la etiqueta de estado (ACTIVO, DISPONIBLE, CANCELADO…) con su color. */
    public static void aplicarEtiqueta(TextView vista, String estado) {
        String valor = estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT);
        if (valor.isEmpty()) {
            vista.setVisibility(View.GONE);
            return;
        }

        int colorTexto;
        int colorFondo;
        switch (valor) {
            case "ACTIVO":
            case "DISPONIBLE":
            case "PROGRAMADO":
            case "FINALIZADO":
            case "ENTREGADO":
            case "COMPLETADA":
                colorTexto = R.color.estado_ok;
                colorFondo = R.color.estado_ok_fondo;
                break;
            case "MANTENIMIENTO":
            case "ASIGNADO":
            case "EN_RUTA":
            case "EN VIAJE":
            case "PENDIENTE":
            case "REGISTRADO":
                colorTexto = R.color.estado_alerta;
                colorFondo = R.color.estado_alerta_fondo;
                break;
            case "ANULADO":
            case "CANCELADA":
                colorTexto = R.color.estado_error;
                colorFondo = R.color.estado_error_fondo;
                break;
            case "CONFIRMADA":
                colorTexto = R.color.brand_primary_dark;
                colorFondo = R.color.estado_ok_fondo;
                break;
            default:
                colorTexto = R.color.estado_off;
                colorFondo = R.color.estado_off_fondo;
                break;
        }

        vista.setText(valor);
        vista.setTextColor(ContextCompat.getColor(vista.getContext(), colorTexto));
        ViewCompat.setBackgroundTintList(vista, ColorStateList.valueOf(
                ContextCompat.getColor(vista.getContext(), colorFondo)));
        vista.setVisibility(View.VISIBLE);
    }

    /** Convierte el campo en un desplegable de solo selección (sin teclado). */
    public static void configurarDesplegable(MaterialAutoCompleteTextView campo, List<String> opciones) {
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                campo.getContext(), android.R.layout.simple_list_item_1, opciones);
        campo.setAdapter(adaptador);
        campo.setKeyListener(null);
        campo.setOnClickListener(v -> campo.showDropDown());
        campo.setOnFocusChangeListener((vista, tieneFoco) -> {
            if (tieneFoco) {
                campo.showDropDown();
            }
        });
    }

    public static String texto(TextView campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    public static void mostrarMensaje(View vista, String mensaje) {
        Snackbar.make(vista, mensaje, Snackbar.LENGTH_LONG).show();
    }

    public static void confirmar(Context contexto, String titulo, String mensaje,
                                 final Runnable alConfirmar) {
        new MaterialAlertDialogBuilder(contexto)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.accion_cancelar, null)
                .setPositiveButton(R.string.accion_aceptar, (dialogo, boton) -> alConfirmar.run())
                .show();
    }

    public static void marcarError(TextInputLayout campo, String mensaje) {
        campo.setError(mensaje);
    }

    /** Quita el mensaje de error en cuanto el usuario escribe en el campo. */
    public static void limpiarErrorAlEscribir(TextInputLayout campo) {
        EditText entrada = campo == null ? null : campo.getEditText();
        if (entrada == null) {
            return;
        }
        entrada.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence texto, int inicio, int antes, int despues) {
            }

            @Override
            public void onTextChanged(CharSequence texto, int inicio, int antes, int despues) {
                campo.setError(null);
            }

            @Override
            public void afterTextChanged(Editable texto) {
            }
        });
    }

    public static void limpiarErrores(TextInputLayout... campos) {
        for (TextInputLayout campo : campos) {
            if (campo != null) {
                campo.setError(null);
            }
        }
    }
}
