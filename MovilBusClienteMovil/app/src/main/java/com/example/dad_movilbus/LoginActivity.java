package com.example.dad_movilbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dad_movilbus.databinding.ActivityLoginBinding;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.net.SessionManager;
import com.example.dad_movilbus.ui.UiUtils;

import org.json.JSONException;
import org.json.JSONObject;

/** Pantalla de inicio de sesión: solo ADMINISTRADOR y VENDEDOR pueden entrar. */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private ApiClient api;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        api = ApiClient.obtener(this);
        sesion = api.getSesion();

        binding.entradaServidor.setText(sesion.getUrlApi());
        UiUtils.limpiarErrorAlEscribir(binding.campoUsuario);
        UiUtils.limpiarErrorAlEscribir(binding.campoPassword);
        UiUtils.limpiarErrorAlEscribir(binding.campoServidor);
        binding.botonEntrar.setOnClickListener(v -> entrar());
        binding.entradaPassword.setOnEditorActionListener((vista, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) {
                entrar();
                return true;
            }
            return false;
        });

        if (sesion.haySesion()) {
            irAlPanel();
        }
    }

    private void entrar() {
        UiUtils.limpiarErrores(binding.campoUsuario, binding.campoPassword, binding.campoServidor);
        binding.textoError.setVisibility(View.GONE);

        String usuario = UiUtils.texto(binding.entradaUsuario);
        String clave = UiUtils.texto(binding.entradaPassword);
        String url = SessionManager.normalizarUrl(UiUtils.texto(binding.entradaServidor));

        if (usuario.isEmpty()) {
            UiUtils.marcarError(binding.campoUsuario, getString(R.string.validacion_obligatorio));
            return;
        }
        if (clave.isEmpty()) {
            UiUtils.marcarError(binding.campoPassword, getString(R.string.validacion_obligatorio));
            return;
        }
        if (url.isEmpty()) {
            UiUtils.marcarError(binding.campoServidor, getString(R.string.login_error_url));
            return;
        }

        sesion.guardarUrlApi(url);
        mostrarCargando(true);

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("username", usuario);
            cuerpo.put("password", clave);
        } catch (JSONException error) {
            mostrarCargando(false);
            mostrarError(getString(R.string.error_generico));
            return;
        }

        api.post("auth/login", cuerpo, (respuesta, error) -> {
            if (isFinishing()) {
                return;
            }
            mostrarCargando(false);

            if (error != null || respuesta == null) {
                mostrarError(error != null ? error : getString(R.string.error_generico));
                return;
            }

            JSONObject datos = respuesta.optJSONObject("usuario");
            String token = respuesta.optString("token", "");
            if (datos == null || token.isEmpty()) {
                mostrarError(getString(R.string.error_generico));
                return;
            }

            String nombre = datos.optString("nombre") + " " + datos.optString("apellido");
            sesion.guardarSesion(token, datos.optString("username"), nombre.trim(),
                    datos.optString("rol"));
            binding.entradaPassword.setText("");
            irAlPanel();
        });
    }

    private void mostrarCargando(boolean cargando) {
        binding.progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        binding.botonEntrar.setEnabled(!cargando);
        binding.botonEntrar.setText(cargando ? R.string.login_verificando : R.string.login_entrar);
    }

    private void mostrarError(String mensaje) {
        binding.textoError.setText(mensaje);
        binding.textoError.setVisibility(View.VISIBLE);
    }

    private void irAlPanel() {
        Intent intencion = new Intent(this, MainActivity.class);
        intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intencion);
        finish();
    }
}
