package com.example.dad_movilbus.ui;

/** Módulo administrativo que se muestra como tarjeta en el panel principal. */
public class Modulo {

    public final String id;
    public final String titulo;
    public final String descripcion;
    public final int icono;
    public final int color;

    public Modulo(String id, String titulo, String descripcion, int icono, int color) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.icono = icono;
        this.color = color;
    }
}
