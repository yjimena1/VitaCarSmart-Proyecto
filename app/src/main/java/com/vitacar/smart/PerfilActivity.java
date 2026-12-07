package com.vitacar.smart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

public class PerfilActivity extends BaseActivity {

    private boolean ignorarCambio = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);
        setupTopBar(getString(R.string.title_perfil));

        // Datos ficticios de ejemplo (tablas choferes, usuarios y vehiculos).
        Object[][] datos = {
                {"Nombre completo", "Carlos Mendoza Rojas", R.drawable.ic_person},
                {"Usuario", "cmendoza", R.drawable.ic_person},
                {"Número de licencia", "LIC-458921", R.drawable.ic_license},
                {"Categoría de licencia", "B", R.drawable.ic_license},
                {"Teléfono", "555-0142", R.drawable.ic_phone},
                {"Estado", "Activo", R.drawable.ic_check},
                {"Vehículo asignado", "ABC-1234 - Toyota Hilux", R.drawable.ic_car},
        };

        LinearLayout lista = findViewById(R.id.llDatos);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < datos.length; i++) {
            View fila = inflater.inflate(R.layout.item_info_row, lista, false);
            ((TextView) fila.findViewById(R.id.tvLabel)).setText((String) datos[i][0]);
            ((TextView) fila.findViewById(R.id.tvValor)).setText((String) datos[i][1]);
            ((ImageView) fila.findViewById(R.id.ivIcon)).setImageResource((Integer) datos[i][2]);
            lista.addView(fila);
        }

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            haptic().alerta();
            android.content.Intent intent = new android.content.Intent(this, LoginActivity.class);
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        setupPreferencias();
        setupBottomNav(R.id.nav_perfil);
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarEstadoSensor();
    }

    /** Interruptores de vibración y de la función experimental de movimientos bruscos. */
    private void setupPreferencias() {
        AppPrefs prefs = new AppPrefs(this);

        MaterialSwitch swVibracion = findViewById(R.id.swVibracion);
        swVibracion.setChecked(prefs.isVibracionActivada());
        swVibracion.setOnCheckedChangeListener((b, activada) -> {
            prefs.setVibracionActivada(activada);
            if (activada) haptic().click(); // muestra cómo se siente
        });

        MaterialSwitch swSensor = findViewById(R.id.swSensor);
        boolean soportado = MovimientoBruscoDetector.isSoportado(this);
        swSensor.setEnabled(soportado);
        swSensor.setChecked(soportado && prefs.isMovimientoBruscoActivado());
        swSensor.setOnCheckedChangeListener((b, activada) -> {
            if (ignorarCambio) return; // cambios hechos por código, no por el usuario
            haptic().click();
            if (!activada) {
                prefs.setMovimientoBruscoActivado(false);
                actualizarDetector();
                actualizarEstadoSensor();
                return;
            }
            // Consentimiento explícito antes de activar el sensor.
            cambiarSinEvento(swSensor, false);
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.pref_sensor_dialog_titulo)
                    .setMessage(R.string.pref_sensor_dialog_msg)
                    .setNegativeButton(R.string.pref_sensor_dialog_cancelar, null)
                    .setPositiveButton(R.string.pref_sensor_dialog_activar, (d, w) -> {
                        prefs.setMovimientoBruscoActivado(true);
                        cambiarSinEvento(swSensor, true);
                        actualizarDetector();
                        actualizarEstadoSensor();
                    })
                    .show();
        });
        actualizarEstadoSensor();
    }

    private void cambiarSinEvento(MaterialSwitch sw, boolean valor) {
        ignorarCambio = true;
        sw.setChecked(valor);
        ignorarCambio = false;
    }

    private void actualizarEstadoSensor() {
        TextView estado = findViewById(R.id.tvSensorEstado);
        if (!MovimientoBruscoDetector.isSoportado(this)) {
            estado.setText(R.string.pref_sensor_no_disponible);
        } else if (new AppPrefs(this).isMovimientoBruscoActivado()) {
            estado.setText(getString(R.string.pref_sensor_eventos, MovimientoBruscoDetector.getEventosSesion()));
        } else {
            estado.setText("");
        }
    }
}
