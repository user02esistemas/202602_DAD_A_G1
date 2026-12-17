package com.example.dad_movilbus.ui;

/** Una tarjeta de cualquiera de las listas administrativas. */
public class Fila {

    public final String titulo;
    public final String subtitulo;
    public final String etiqueta;
    public final Object dato;

    public Fila(String titulo, String subtitulo, String etiqueta, Object dato) {
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.etiqueta = etiqueta;
        this.dato = dato;
    }
}
