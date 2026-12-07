package com.vitacar.smart;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * Respuesta háptica centralizada de VitaCar Smart.
 *
 * <ul>
 *   <li>{@link #click()}: toque ligero (navegación, menús, tarjetas, filtros).</li>
 *   <li>{@link #confirmar()}: acción importante (Ingresar, Registrar, Guardar, Enviar reporte).</li>
 *   <li>{@link #alerta()}: aviso (cerrar sesión, movimiento brusco detectado).</li>
 * </ul>
 *
 * Todas las vibraciones duran menos de ~150 ms. Si el equipo no tiene vibrador,
 * si la vibración está desactivada en Perfil o si el sistema lanza una excepción,
 * las llamadas simplemente no hacen nada.
 */
public final class HapticManager {

    private static HapticManager instancia;

    private final Vibrator vibrador;
    private final AppPrefs prefs;

    public static synchronized HapticManager get(Context context) {
        if (instancia == null) {
            instancia = new HapticManager(context.getApplicationContext());
        }
        return instancia;
    }

    private HapticManager(Context appContext) {
        prefs = new AppPrefs(appContext);
        Vibrator v = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) v = vm.getDefaultVibrator();
            } else {
                v = (Vibrator) appContext.getSystemService(Context.VIBRATOR_SERVICE);
            }
        } catch (RuntimeException ignorada) {
            v = null;
        }
        vibrador = v;
    }

    /** true si el equipo tiene un vibrador utilizable. */
    public boolean isDisponible() {
        return vibrador != null && vibrador.hasVibrator();
    }

    /** Toque ligero y sutil. */
    public void click() {
        if (!puedeVibrar()) return;
        VibrationEffect efecto;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            efecto = VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK);
        } else {
            efecto = VibrationEffect.createOneShot(12, 60);
        }
        vibrar(efecto);
    }

    /** Acción importante o confirmada: un pulso firme y breve. */
    public void confirmar() {
        if (!puedeVibrar()) return;
        VibrationEffect efecto;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            efecto = VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK);
        } else {
            efecto = VibrationEffect.createOneShot(30, 140);
        }
        vibrar(efecto);
    }

    /** Aviso: dos pulsos cortos (≈130 ms en total). */
    public void alerta() {
        if (!puedeVibrar()) return;
        VibrationEffect efecto;
        if (vibrador.hasAmplitudeControl()) {
            efecto = VibrationEffect.createWaveform(new long[]{0, 35, 60, 35}, new int[]{0, 180, 0, 180}, -1);
        } else {
            efecto = VibrationEffect.createWaveform(new long[]{0, 35, 60, 35}, -1);
        }
        vibrar(efecto);
    }

    private boolean puedeVibrar() {
        return prefs.isVibracionActivada() && isDisponible();
    }

    private void vibrar(VibrationEffect efecto) {
        try {
            vibrador.vibrate(efecto);
        } catch (RuntimeException ignorada) {
            // Sin permiso o servicio de vibración no disponible: no es un error de la app.
        }
    }
}
