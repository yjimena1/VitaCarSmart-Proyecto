package com.vitacar.smart;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

/**
 * FUNCIÓN EXPERIMENTAL: detecta frenadas, aceleraciones o giros bruscos con el acelerómetro.
 *
 * Reglas de privacidad y consumo:
 *  - Solo funciona si el usuario la activó en Perfil (desactivada por defecto).
 *  - Se registra en onResume y se libera en onPause de cada pantalla: nunca queda activa
 *    en segundo plano.
 *  - No guarda ni envía lecturas. Solo mantiene un contador en memoria de la sesión
 *    actual (se pierde al cerrar la app).
 *
 * Heurística: aceleración lineal (sin gravedad) superior a UMBRAL durante
 * MUESTRAS_SEGUIDAS lecturas consecutivas, con un enfriamiento de ENFRIAMIENTO_MS.
 * Es aproximada: depende de cómo esté colocado el teléfono dentro del vehículo.
 */
public class MovimientoBruscoDetector implements SensorEventListener {

    public interface Listener {
        void onMovimientoBrusco();
    }

    /** m/s² (≈0,4 g). Una frenada fuerte ronda 4–6 m/s². */
    private static final float UMBRAL = 4.0f;
    private static final int MUESTRAS_SEGUIDAS = 2;
    private static final long ENFRIAMIENTO_MS = 5000;
    private static final float ALFA_GRAVEDAD = 0.8f;

    private static int eventosSesion = 0;

    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final boolean esLineal;
    private final Listener listener;

    private final float[] gravedad = new float[3];
    private int seguidas = 0;
    private long ultimoEvento = 0;
    private boolean activo = false;

    public MovimientoBruscoDetector(Context context, Listener listener) {
        this.listener = listener;
        sensorManager = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        Sensor lineal = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        if (lineal != null) {
            sensor = lineal;
            esLineal = true;
        } else {
            sensor = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            esLineal = false;
        }
    }

    public static boolean isSoportado(Context context) {
        SensorManager sm = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        return sm != null && (sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null
                || sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null);
    }

    public static int getEventosSesion() {
        return eventosSesion;
    }

    public void iniciar() {
        if (activo || sensor == null) return;
        seguidas = 0;
        gravedad[0] = gravedad[1] = gravedad[2] = 0f;
        // SENSOR_DELAY_UI (~16 Hz): suficiente para eventos de cientos de ms y ahorra batería.
        activo = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
    }

    public void detener() {
        if (!activo) return;
        sensorManager.unregisterListener(this);
        activo = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0], y = event.values[1], z = event.values[2];
        if (!esLineal) {
            // Filtro paso-bajo para estimar la gravedad y quitarla de la lectura.
            gravedad[0] = ALFA_GRAVEDAD * gravedad[0] + (1 - ALFA_GRAVEDAD) * x;
            gravedad[1] = ALFA_GRAVEDAD * gravedad[1] + (1 - ALFA_GRAVEDAD) * y;
            gravedad[2] = ALFA_GRAVEDAD * gravedad[2] + (1 - ALFA_GRAVEDAD) * z;
            x -= gravedad[0];
            y -= gravedad[1];
            z -= gravedad[2];
        }
        double magnitud = Math.sqrt(x * x + y * y + z * z);
        if (magnitud >= UMBRAL) {
            seguidas++;
        } else {
            seguidas = 0;
        }
        long ahora = SystemClock.elapsedRealtime();
        if (seguidas >= MUESTRAS_SEGUIDAS && ahora - ultimoEvento > ENFRIAMIENTO_MS) {
            ultimoEvento = ahora;
            seguidas = 0;
            eventosSesion++;
            listener.onMovimientoBrusco();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No se usa.
    }
}
