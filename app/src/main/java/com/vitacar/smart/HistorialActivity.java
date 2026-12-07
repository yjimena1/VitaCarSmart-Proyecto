package com.vitacar.smart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.chip.ChipGroup;

public class HistorialActivity extends BaseActivity {

    // tipo, título, detalle, fecha, estado, nivel (ok / warn / err). Datos ficticios.
    private static final String[][] DATOS = {
            {"combustible", "Carga de combustible", "35.50 L  -  $48.20", "28/11/2026  07:45", "Registrado", "ok"},
            {"kilometraje", "Kilometraje registrado", "45,820 km", "28/11/2026  07:40", "Registrado", "ok"},
            {"partida", "Hora de partida", "Salida registrada a las 07:30", "28/11/2026", "Registrado", "ok"},
            {"llegada", "Hora de llegada", "Llegada registrada a las 17:10", "27/11/2026", "Registrado", "ok"},
            {"fallas", "Falla reportada", "Ruido en el sistema de frenos", "27/11/2026  09:15", "Abierta", "err"},
            {"mantenimiento", "Mantenimiento preventivo", "Cambio de aceite y filtros  -  $120.00", "25/11/2026", "Pendiente", "warn"},
            {"fallas", "Falla reportada", "Luz de aceite intermitente", "20/11/2026  16:02", "En proceso", "warn"},
            {"combustible", "Carga de combustible", "40.00 L  -  $54.80", "19/11/2026  18:20", "Registrado", "ok"},
            {"mantenimiento", "Mantenimiento correctivo", "Cambio de batería  -  $95.00", "12/11/2026", "Completado", "ok"},
    };

    private static final int[] CHIPS = {R.id.chip_todos, R.id.chip_combustible, R.id.chip_kilometraje,
            R.id.chip_fallas, R.id.chip_mantenimiento, R.id.chip_partida, R.id.chip_llegada};
    private static final String[] TIPOS = {"todos", "combustible", "kilometraje", "fallas",
            "mantenimiento", "partida", "llegada"};

    private LinearLayout lista;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial);
        setupTopBar(getString(R.string.title_historial));

        lista = findViewById(R.id.llLista);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String[] d : DATOS) {
            View item = inflater.inflate(R.layout.item_historial, lista, false);
            item.setTag(d[0]);
            ImageView icono = item.findViewById(R.id.ivIcon);
            icono.setImageResource(iconoDe(d[0]));
            icono.setColorFilter(ContextCompat.getColor(this, R.color.vc_primary));
            ((TextView) item.findViewById(R.id.tvTitulo)).setText(d[1]);
            ((TextView) item.findViewById(R.id.tvDetalle)).setText(d[2]);
            ((TextView) item.findViewById(R.id.tvFecha)).setText(d[3]);

            TextView estado = item.findViewById(R.id.tvEstado);
            estado.setText(d[4]);
            int fondo, texto;
            if (d[5].equals("ok")) { fondo = R.drawable.bg_chip_success; texto = R.color.vc_success; }
            else if (d[5].equals("warn")) { fondo = R.drawable.bg_chip_warning; texto = R.color.vc_warning; }
            else { fondo = R.drawable.bg_chip_error; texto = R.color.vc_error; }
            estado.setBackgroundResource(fondo);
            estado.setTextColor(ContextCompat.getColor(this, texto));
            lista.addView(item);
        }

        ChipGroup filtros = findViewById(R.id.chipsFiltro);
        filtros.setOnCheckedStateChangeListener((group, ids) -> {
            haptic().click();
            String tipo = "todos";
            if (!ids.isEmpty()) {
                for (int i = 0; i < CHIPS.length; i++) {
                    if (CHIPS[i] == ids.get(0)) tipo = TIPOS[i];
                }
            }
            filtrar(tipo);
        });

        setupBottomNav(R.id.nav_historial);
    }

    private void filtrar(String tipo) {
        for (int i = 0; i < lista.getChildCount(); i++) {
            View item = lista.getChildAt(i);
            boolean visible = tipo.equals("todos") || tipo.equals(item.getTag());
            item.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private int iconoDe(String tipo) {
        switch (tipo) {
            case "combustible": return R.drawable.ic_fuel;
            case "kilometraje": return R.drawable.ic_speed;
            case "fallas": return R.drawable.ic_warning;
            case "mantenimiento": return R.drawable.ic_build;
            case "partida": return R.drawable.ic_play;
            default: return R.drawable.ic_flag;
        }
    }
}
