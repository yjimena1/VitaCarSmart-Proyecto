package com.vitacar.smart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.Calendar;

public class DashboardActivity extends BaseActivity {

    private static final class Acceso {
        final String titulo, subtitulo;
        final int icono, color;
        final Class<?> destino;

        Acceso(String titulo, String subtitulo, int icono, int color, Class<?> destino) {
            this.titulo = titulo;
            this.subtitulo = subtitulo;
            this.icono = icono;
            this.color = color;
            this.destino = destino;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String saludo = hora < 12 ? "Buenos días" : (hora < 19 ? "Buenas tardes" : "Buenas noches");
        ((TextView) findViewById(R.id.tvSaludo)).setText(saludo + ", bienvenido");

        Acceso[] accesos = {
                new Acceso("Combustible", "Registrar carga", R.drawable.ic_fuel, R.color.vc_primary, CombustibleActivity.class),
                new Acceso("Kilometraje", "Lectura del odómetro", R.drawable.ic_speed, R.color.vc_primary_dark, KilometrajeActivity.class),
                new Acceso("Fallas", "Reportar una falla", R.drawable.ic_warning, R.color.vc_warning, FallasActivity.class),
                new Acceso("Mantenimiento", "Servicios del vehículo", R.drawable.ic_build, R.color.vc_dark, MantenimientoActivity.class),
                new Acceso("Partida", "Registrar salida", R.drawable.ic_play, R.color.vc_success, PartidaActivity.class),
                new Acceso("Llegada", "Registrar arribo", R.drawable.ic_flag, R.color.vc_error, LlegadaActivity.class),
                new Acceso(getString(R.string.acceso_mapa_titulo), getString(R.string.acceso_mapa_sub),
                        R.drawable.ic_map, R.color.vc_primary, ServiciosMapActivity.class),
        };

        GridLayout grid = findViewById(R.id.gridAccesos);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < accesos.length; i++) {
            Acceso a = accesos[i];
            View tarjeta = inflater.inflate(R.layout.item_quick_access, grid, false);
            ImageView icono = tarjeta.findViewById(R.id.ivIcon);
            icono.setImageResource(a.icono);
            icono.setColorFilter(ContextCompat.getColor(this, a.color));
            ((TextView) tarjeta.findViewById(R.id.tvTitulo)).setText(a.titulo);
            ((TextView) tarjeta.findViewById(R.id.tvSub)).setText(a.subtitulo);
            tarjeta.setOnClickListener(v -> {
                haptic().click();
                goTo(a.destino);
            });

            // El último acceso (Mapa de servicios) ocupa todo el ancho de la fila.
            boolean anchoCompleto = (i == accesos.length - 1) && (accesos.length % 2 == 1);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, anchoCompleto ? 2 : 1, 1f));
            lp.width = 0;
            int m = (int) (6 * getResources().getDisplayMetrics().density);
            lp.setMargins(m, m, m, m);
            grid.addView(tarjeta, lp);
        }

        setupBottomNav(R.id.nav_inicio);
    }
}
