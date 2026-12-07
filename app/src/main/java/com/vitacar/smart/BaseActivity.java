package com.vitacar.smart;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.Locale;

/**
 * Funciones de interfaz compartidas por todas las pantallas (barra superior,
 * navegación, selectores de fecha y hora). No contiene lógica de negocio.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private MovimientoBruscoDetector detector;

    /** Respuesta háptica compartida (vibración corta y sutil). */
    protected HapticManager haptic() {
        return HapticManager.get(this);
    }

    /** Las pantallas que no deban usar sensores (p. ej. el login) devuelven false. */
    protected boolean usaSensores() {
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarDetector();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Los sensores nunca quedan activos fuera de pantalla.
        if (detector != null) detector.detener();
    }

    /** Inicia o detiene el detector experimental según la preferencia del usuario. */
    protected void actualizarDetector() {
        boolean activar = usaSensores()
                && new AppPrefs(this).isMovimientoBruscoActivado()
                && MovimientoBruscoDetector.isSoportado(this);
        if (!activar) {
            if (detector != null) detector.detener();
            return;
        }
        if (detector == null) {
            detector = new MovimientoBruscoDetector(this, () -> {
                haptic().alerta();
                Toast.makeText(this, R.string.aviso_movimiento_brusco, Toast.LENGTH_SHORT).show();
            });
        }
        detector.iniciar();
    }

    /** Barra superior con título y botón de regreso al Dashboard. */
    protected void setupTopBar(String title) {
        ((TextView) findViewById(R.id.tvTitle)).setText(title);
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            haptic().click();
            goToDashboard();
        });
    }

    protected void goTo(Class<?> destino) {
        startActivity(new Intent(this, destino));
    }

    protected void goToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /** Menú inferior: Inicio, Mapa, Historial y Perfil. */
    protected void setupBottomNav(int selectedId) {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(selectedId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedId) return true;
            haptic().click();
            if (id == R.id.nav_inicio) {
                goToDashboard();
            } else {
                Class<?> destino;
                if (id == R.id.nav_historial) destino = HistorialActivity.class;
                else if (id == R.id.nav_mapa) destino = ServiciosMapActivity.class;
                else destino = PerfilActivity.class;
                goTo(destino);
                overridePendingTransition(0, 0);
                if (selectedId != R.id.nav_inicio) finish();
            }
            return true;
        });
    }

    /** Botones Registrar / Volver de los formularios (solo visuales en esta etapa). */
    protected void setupFormButtons(String textoRegistrar) {
        MaterialButton registrar = findViewById(R.id.btnRegistrar);
        registrar.setText(textoRegistrar);
        registrar.setOnClickListener(v -> {
            haptic().confirmar();
            Toast.makeText(this, R.string.msg_demo, Toast.LENGTH_SHORT).show();
            goToDashboard();
        });
        findViewById(R.id.btnVolver).setOnClickListener(v -> {
            haptic().click();
            goToDashboard();
        });
    }

    /** Campo de fecha con calendario; muestra la fecha de hoy por defecto. */
    protected void setupDate(int editTextId) {
        EditText campo = findViewById(editTextId);
        Calendar hoy = Calendar.getInstance();
        campo.setText(formatDate(hoy.get(Calendar.DAY_OF_MONTH), hoy.get(Calendar.MONTH), hoy.get(Calendar.YEAR)));
        campo.setOnClickListener(v -> {
            haptic().click();
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this,
                    (view, y, m, d) -> campo.setText(formatDate(d, m, y)),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    private String formatDate(int d, int m, int y) {
        return String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y);
    }

    /** Tarjeta destacada con selector visual de hora. */
    protected void setupTimePicker() {
        TextView hora = findViewById(R.id.tvHora);
        Calendar ahora = Calendar.getInstance();
        hora.setText(String.format(Locale.getDefault(), "%02d:%02d",
                ahora.get(Calendar.HOUR_OF_DAY), ahora.get(Calendar.MINUTE)));
        findViewById(R.id.cardHora).setOnClickListener(v -> {
            haptic().click();
            String[] partes = hora.getText().toString().split(":");
            new TimePickerDialog(this,
                    (view, h, m) -> hora.setText(String.format(Locale.getDefault(), "%02d:%02d", h, m)),
                    Integer.parseInt(partes[0]), Integer.parseInt(partes[1]), true).show();
        });
    }

    /** Lista desplegable con opciones fijas. */
    protected void setupDropdown(int id, String[] opciones, int seleccion) {
        AutoCompleteTextView dd = findViewById(id);
        dd.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, opciones));
        dd.setText(opciones[seleccion], false);
        dd.setOnItemClickListener((parent, view, position, rowId) -> haptic().click());
    }
}
