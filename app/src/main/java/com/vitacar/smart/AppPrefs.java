package com.vitacar.smart;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Preferencias locales de la aplicación (SharedPreferences, solo en el teléfono).
 * Aquí únicamente se guardan interruptores de configuración; no hay datos de
 * conducción, ubicación ni movimiento.
 */
public final class AppPrefs {

    private static final String ARCHIVO = "vitacar_prefs";
    private static final String KEY_VIBRACION = "vibracion_activada";
    private static final String KEY_SENSOR = "movimiento_brusco_activado";

    private final SharedPreferences prefs;

    public AppPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    /** La vibración está activada por defecto. */
    public boolean isVibracionActivada() {
        return prefs.getBoolean(KEY_VIBRACION, true);
    }

    public void setVibracionActivada(boolean activada) {
        prefs.edit().putBoolean(KEY_VIBRACION, activada).apply();
    }

    /** La detección de movimientos bruscos (experimental) está desactivada por defecto. */
    public boolean isMovimientoBruscoActivado() {
        return prefs.getBoolean(KEY_SENSOR, false);
    }

    public void setMovimientoBruscoActivado(boolean activada) {
        prefs.edit().putBoolean(KEY_SENSOR, activada).apply();
    }
}
