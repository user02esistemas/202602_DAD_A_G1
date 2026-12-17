package com.example.dad_movilbus.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.example.dad_movilbus.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Pide DNI y/o estado y avisa a la pantalla cuando el filtro cambia. */
public final class FiltroDialogo {

    private FiltroDialogo() {
    }

    /**
     * @param estados   estados válidos del módulo; el primer elemento del desplegable es
     *                  "todos", que equivale a no filtrar por estado.
     * @param alCambiar se ejecuta solo si el filtro aplicado es distinto al anterior.
     */
    public static void mostrar(Context contexto, List<String> estados, Filtros filtros,
                               Runnable alCambiar) {
        View vista = LayoutInflater.from(contexto).inflate(R.layout.dialogo_filtro, null);
        TextInputLayout campoDni = vista.findViewById(R.id.campoFiltroDni);
        TextInputEditText entradaDni = vista.findViewById(R.id.entradaFiltroDni);
        MaterialAutoCompleteTextView entradaEstado = vista.findViewById(R.id.entradaFiltroEstado);

        final List<String> opciones = new ArrayList<>();
        final String todos = contexto.getString(R.string.filtro_todos);
        opciones.add(todos);
        opciones.addAll(estados);
        UiUtils.configurarDesplegable(entradaEstado, opciones);
        UiUtils.limpiarErrorAlEscribir(campoDni);

        entradaDni.setText(filtros.getDni());
        int posicion = estados.indexOf(filtros.getEstado());
        entradaEstado.setText(posicion >= 0 ? estados.get(posicion) : todos, false);

        // Los botones viven dentro del layout; así se valida el DNI sin cerrar el
        // diálogo y no aparece un "Cerrar" extra debajo de Aplicar.
        AlertDialog dialogo = new MaterialAlertDialogBuilder(contexto)
                .setTitle(R.string.filtro_titulo)
                .setView(vista)
                .create();

        vista.findViewById(R.id.botonFiltroAplicar).setOnClickListener(
                v -> aplicar(dialogo, campoDni, entradaDni, entradaEstado, estados, filtros, alCambiar));
        vista.findViewById(R.id.botonFiltroLimpiar).setOnClickListener(
                v -> limpiar(dialogo, campoDni, entradaDni, entradaEstado, todos, filtros, alCambiar));

        dialogo.show();
    }

    private static void aplicar(AlertDialog dialogo, TextInputLayout campoDni,
                                TextInputEditText entradaDni,
                                MaterialAutoCompleteTextView entradaEstado,
                                List<String> estados, Filtros filtros, Runnable alCambiar) {
        String dni = UiUtils.texto(entradaDni);
        if (!dni.isEmpty() && !dni.matches("\\d{8}")) {
            UiUtils.marcarError(campoDni, campoDni.getContext().getString(R.string.validacion_dni));
            return;
        }
        UiUtils.limpiarErrores(campoDni);

        String elegido = UiUtils.texto(entradaEstado);
        String estado = estados.contains(elegido) ? elegido : "";

        boolean cambio = !dni.equals(filtros.getDni()) || !estado.equals(filtros.getEstado());
        filtros.setDni(dni);
        filtros.setEstado(estado);
        dialogo.dismiss();
        if (cambio) {
            alCambiar.run();
        }
    }

    private static void limpiar(AlertDialog dialogo, TextInputLayout campoDni,
                                TextInputEditText entradaDni,
                                MaterialAutoCompleteTextView entradaEstado, String todos,
                                Filtros filtros, Runnable alCambiar) {
        boolean habiaFiltro = filtros.activo();
        entradaDni.setText("");
        entradaEstado.setText(todos, false);
        UiUtils.limpiarErrores(campoDni);
        filtros.setDni("");
        filtros.setEstado("");
        dialogo.dismiss();
        if (habiaFiltro) {
            alCambiar.run();
        }
    }
}
