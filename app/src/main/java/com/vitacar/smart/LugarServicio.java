package com.vitacar.smart;

import java.util.Locale;

/** Un establecimiento devuelto por Google Places (nunca se crean lugares de ejemplo). */
public final class LugarServicio {

    public final String id;
    public final String nombre;
    /** null si Places no la entrega. */
    public final String direccion;
    public final double latitud;
    public final double longitud;
    /** null si Places no la entrega. */
    public final Double calificacion;
    public final int cantidadCalificaciones;
    /** null si Places no informa el horario. */
    public final Boolean abiertoAhora;
    public final CategoriaServicio categoria;
    /** Distancia en línea recta desde la ubicación del dispositivo, en metros. */
    public final float distanciaMetros;

    public LugarServicio(String id, String nombre, String direccion, double latitud, double longitud,
                         Double calificacion, int cantidadCalificaciones, Boolean abiertoAhora,
                         CategoriaServicio categoria, float distanciaMetros) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.calificacion = calificacion;
        this.cantidadCalificaciones = cantidadCalificaciones;
        this.abiertoAhora = abiertoAhora;
        this.categoria = categoria;
        this.distanciaMetros = distanciaMetros;
    }

    /** "850 m" o "2.3 km". */
    public static String formatearDistancia(float metros) {
        if (metros < 1000f) {
            return String.format(Locale.getDefault(), "%d m", Math.round(metros / 10f) * 10);
        }
        return String.format(Locale.getDefault(), "%.1f km", metros / 1000f);
    }
}
