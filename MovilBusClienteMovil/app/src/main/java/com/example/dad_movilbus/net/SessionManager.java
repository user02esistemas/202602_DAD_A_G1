package com.example.dad_movilbus.net;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.dad_movilbus.BuildConfig;

/**
 * Guarda la URL de la API y la sesión del usuario en SharedPreferences.
 * La URL se puede editar desde el login para apuntar a PythonAnywhere.
 */
public class SessionManager {

    private static final String PREFS = "movilbus_sesion";
    private static final String CLAVE_URL = "api_url";
    private static final String CLAVE_TOKEN = "token";
    private static final String CLAVE_NOMBRE = "nombre";
    private static final String CLAVE_ROL = "rol";
    private static final String CLAVE_USUARIO = "username";

    private final SharedPreferences preferencias;

    public SessionManager(Context contexto) {
        preferencias = contexto.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Normaliza lo que escribe el usuario: agrega el esquema, /api y la barra final.
     *
     * Si no se escribe esquema, se usa http:// para localhost y direcciones de red
     * privada (10.x, 192.168.x, 172.16-31.x, 10.0.2.2 del emulador), porque ahi la
     * API de desarrollo no tiene certificado. Para cualquier otro host se usa
     * https://, que es lo esperado en un servidor publicado.
     */
    public static String normalizarUrl(String url) {
        String limpia = url == null ? "" : url.trim();
        if (limpia.isEmpty()) {
            return "";
        }
        if (!limpia.startsWith("http://") && !limpia.startsWith("https://")) {
            limpia = (esHostLocal(limpia) ? "http://" : "https://") + limpia;
        }
        while (limpia.endsWith("/")) {
            limpia = limpia.substring(0, limpia.length() - 1);
        }
        if (!limpia.endsWith("/api")) {
            limpia = limpia + "/api";
        }
        return limpia + "/";
    }

    /** true si el host (sin esquema) es localhost o una IP de red privada. */
    private static boolean esHostLocal(String sinEsquema) {
        String host = sinEsquema;
        int barra = host.indexOf('/');
        if (barra >= 0) {
            host = host.substring(0, barra);
        }
        int dosPuntos = host.lastIndexOf(':');
        if (dosPuntos >= 0) {
            host = host.substring(0, dosPuntos);
        }
        host = host.toLowerCase(java.util.Locale.ROOT);
        if (host.equals("localhost") || host.equals("127.0.0.1") || host.equals("::1")) {
            return true;
        }
        String[] partes = host.split("\\.");
        if (partes.length != 4) {
            return false;
        }
        try {
            int a = Integer.parseInt(partes[0]);
            int b = Integer.parseInt(partes[1]);
            if (a == 10 || a == 127) {
                return true;
            }
            if (a == 192 && b == 168) {
                return true;
            }
            return a == 172 && b >= 16 && b <= 31;
        } catch (NumberFormatException error) {
            return false;
        }
    }

    public String getUrlApi() {
        String guardada = preferencias.getString(CLAVE_URL, null);
        return guardada == null || guardada.isEmpty() ? BuildConfig.API_BASE_URL : guardada;
    }

    public void guardarUrlApi(String url) {
        preferencias.edit().putString(CLAVE_URL, normalizarUrl(url)).apply();
    }

    public void guardarSesion(String token, String username, String nombre, String rol) {
        preferencias.edit()
                .putString(CLAVE_TOKEN, token)
                .putString(CLAVE_USUARIO, username)
                .putString(CLAVE_NOMBRE, nombre)
                .putString(CLAVE_ROL, rol)
                .apply();
    }

    public String getToken() {
        return preferencias.getString(CLAVE_TOKEN, null);
    }

    public String getNombre() {
        return preferencias.getString(CLAVE_NOMBRE, "");
    }

    public String getUsuario() {
        return preferencias.getString(CLAVE_USUARIO, "");
    }

    public String getRol() {
        return preferencias.getString(CLAVE_ROL, "");
    }

    public boolean haySesion() {
        return getToken() != null;
    }

    public boolean esAdministrador() {
        return "ADMINISTRADOR".equalsIgnoreCase(getRol());
    }

    public void cerrarSesion() {
        preferencias.edit()
                .remove(CLAVE_TOKEN)
                .remove(CLAVE_NOMBRE)
                .remove(CLAVE_ROL)
                .remove(CLAVE_USUARIO)
                .apply();
    }
}
