package com.example.dad_movilbus.ui;

import android.content.Intent;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dad_movilbus.LoginActivity;
import com.example.dad_movilbus.net.ApiClient;
import com.google.android.material.appbar.MaterialToolbar;

/** Comportamiento común de los formularios: barra, progreso, avisos y sesión. */
public abstract class FormularioAdminActivity extends AppCompatActivity {

    protected ApiClient api;
    private ProgressBar progreso;

    protected void iniciarFormulario(MaterialToolbar toolbar, String titulo, ProgressBar progreso) {
        api = ApiClient.obtener(this);
        this.progreso = progreso;
        toolbar.setTitle(titulo);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (api != null && !api.getSesion().haySesion()) {
            irAlLogin();
        }
    }

    protected void cargando(boolean activo, View botonGuardar) {
        if (progreso != null) {
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
        }
        if (botonGuardar != null) {
            botonGuardar.setEnabled(!activo);
        }
    }

    protected void aviso(String mensaje) {
        UiUtils.mostrarMensaje(findViewById(android.R.id.content), mensaje);
    }

    protected void confirmarExito(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
        finish();
    }

    protected void irAlLogin() {
        Intent intencion = new Intent(this, LoginActivity.class);
        intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intencion);
        finish();
    }
}
