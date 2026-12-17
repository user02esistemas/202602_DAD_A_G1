package com.example.dad_movilbus.net;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Comprueba que la URL del servidor elige http en redes locales y https fuera. */
public class SessionManagerUrlTest {

    @Test
    public void agregarHttpParaRedesPrivadas() {
        assertEquals("http://192.168.1.10:5000/api/",
                SessionManager.normalizarUrl("192.168.1.10:5000"));
        assertEquals("http://10.0.2.2:5000/api/",
                SessionManager.normalizarUrl("10.0.2.2:5000/api/"));
        assertEquals("http://127.0.0.1:5000/api/",
                SessionManager.normalizarUrl("127.0.0.1:5000"));
        assertEquals("http://localhost:5000/api/",
                SessionManager.normalizarUrl("localhost:5000"));
        assertEquals("http://172.20.0.5:8080/api/",
                SessionManager.normalizarUrl("172.20.0.5:8080"));
    }

    @Test
    public void agregarApiAlContextoDelWarRmi() {
        assertEquals("http://10.0.2.2:8080/MovilBusRMI/api/",
                SessionManager.normalizarUrl("10.0.2.2:8080/MovilBusRMI"));
        assertEquals("http://192.168.1.10:8080/MovilBusRMI/api/",
                SessionManager.normalizarUrl("http://192.168.1.10:8080/MovilBusRMI/api/"));
    }

    @Test
    public void agregarHttpsParaHostsPublicos() {
        assertEquals("https://movilbus.pythonanywhere.com/api/",
                SessionManager.normalizarUrl("movilbus.pythonanywhere.com"));
        assertEquals("https://172.32.0.5/api/",
                SessionManager.normalizarUrl("172.32.0.5"));
    }

    @Test
    public void respetarEsquemaEscritoPorElUsuario() {
        assertEquals("http://192.168.1.10:5000/api/",
                SessionManager.normalizarUrl("http://192.168.1.10:5000/"));
        assertEquals("https://midominio.com/api/",
                SessionManager.normalizarUrl("https://midominio.com/api"));
        assertEquals("http://mi-servidor.local:8080/api/",
                SessionManager.normalizarUrl("http://mi-servidor.local:8080"));
    }

    @Test
    public void textoVacioSigueVacio() {
        assertEquals("", SessionManager.normalizarUrl(null));
        assertEquals("", SessionManager.normalizarUrl("   "));
    }
}
