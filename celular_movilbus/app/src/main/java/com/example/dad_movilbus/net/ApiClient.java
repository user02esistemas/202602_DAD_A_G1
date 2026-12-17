package com.example.dad_movilbus.net;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.dad_movilbus.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente HTTP de la API MovilBus.
 *
 * No usa librerías externas: HttpURLConnection para la red y org.json (incluido
 * en Android) para leer las respuestas. Todos los métodos entregan el resultado
 * en el hilo principal, por lo que se pueden actualizar vistas directamente.
 */
public class ApiClient {

    /** Resultado de una llamada: o llega la respuesta JSON, o llega un mensaje de error. */
    public interface Callback {
        void alResponder(JSONObject respuesta, String error);
    }

    private static ApiClient instancia;

    private final Context contexto;
    private final SessionManager sesion;
    private final ExecutorService ejecutor = Executors.newFixedThreadPool(3);
    private final Handler principal = new Handler(Looper.getMainLooper());

    private ApiClient(Context contexto) {
        this.contexto = contexto.getApplicationContext();
        this.sesion = new SessionManager(this.contexto);
    }

    public static synchronized ApiClient obtener(Context contexto) {
        if (instancia == null) {
            instancia = new ApiClient(contexto);
        }
        return instancia;
    }

    public SessionManager getSesion() {
        return sesion;
    }

    public void get(String ruta, Callback callback) {
        pedir("GET", ruta, null, callback);
    }

    public void post(String ruta, JSONObject cuerpo, Callback callback) {
        pedir("POST", ruta, cuerpo, callback);
    }

    public void put(String ruta, JSONObject cuerpo, Callback callback) {
        pedir("PUT", ruta, cuerpo, callback);
    }

    public void delete(String ruta, Callback callback) {
        pedir("DELETE", ruta, null, callback);
    }

    public void pedir(final String metodo, final String ruta, final JSONObject cuerpo,
                      final Callback callback) {
        ejecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject respuesta = ejecutar(metodo, ruta, cuerpo);
                    principal.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.alResponder(respuesta, null);
                        }
                    });
                } catch (final ErrorApi error) {
                    if (error.codigo == 401) {
                        sesion.cerrarSesion();
                    }
                    principal.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.alResponder(null, error.getMessage());
                        }
                    });
                } catch (final Exception error) {
                    principal.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.alResponder(null, contexto.getString(R.string.error_conexion));
                        }
                    });
                }
            }
        });
    }

    private JSONObject ejecutar(String metodo, String ruta, JSONObject cuerpo) throws ErrorApi {
        HttpURLConnection conexion = null;
        try {
            String urlBase = sesion.getUrlApi();
            if (ruta.startsWith("/")) {
                ruta = ruta.substring(1);
            }
            URL url = new URL(urlBase + ruta);
            conexion = (HttpURLConnection) url.openConnection();
            conexion.setRequestMethod(metodo);
            conexion.setConnectTimeout(15000);
            conexion.setReadTimeout(25000);
            conexion.setRequestProperty("Accept", "application/json");

            String token = sesion.getToken();
            if (token != null) {
                conexion.setRequestProperty("Authorization", "Bearer " + token);
            }

            if (cuerpo != null) {
                byte[] datos = cuerpo.toString().getBytes(StandardCharsets.UTF_8);
                conexion.setDoOutput(true);
                conexion.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conexion.setFixedLengthStreamingMode(datos.length);
                try (OutputStream salida = conexion.getOutputStream()) {
                    salida.write(datos);
                }
            }

            int codigo = conexion.getResponseCode();
            InputStream flujo = codigo >= 400 ? conexion.getErrorStream() : conexion.getInputStream();
            String texto = leer(flujo);

            JSONObject respuesta;
            if (texto.trim().isEmpty()) {
                respuesta = new JSONObject();
            } else {
                try {
                    respuesta = new JSONObject(texto);
                } catch (JSONException error) {
                    if (codigo >= 400) {
                        throw new ErrorApi(codigo, contexto.getString(R.string.error_generico));
                    }
                    throw new ErrorApi(codigo, contexto.getString(R.string.error_generico));
                }
            }

            if (codigo >= 400) {
                String mensaje = respuesta.optString("error", "");
                if (mensaje.isEmpty()) {
                    mensaje = contexto.getString(R.string.error_generico) + " (" + codigo + ")";
                }
                throw new ErrorApi(codigo, mensaje);
            }
            return respuesta;
        } catch (IOException error) {
            throw new ErrorApi(0, contexto.getString(R.string.error_conexion));
        } finally {
            if (conexion != null) {
                conexion.disconnect();
            }
        }
    }

    private String leer(InputStream flujo) throws IOException {
        if (flujo == null) {
            return "";
        }
        StringBuilder texto = new StringBuilder();
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                texto.append(linea);
            }
        }
        return texto.toString();
    }

    /** Error de la API con su código HTTP (0 cuando falló la conexión). */
    public static class ErrorApi extends Exception {
        public final int codigo;

        public ErrorApi(int codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }
    }
}
