package com.vitacar.smart;

import android.os.Bundle;

public class MantenimientoActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mantenimiento);
        setupTopBar(getString(R.string.title_mantenimiento));
        setupDate(R.id.etFecha);
        setupDropdown(R.id.ddTipo, new String[]{"Preventivo", "Correctivo"}, 0);
        setupDropdown(R.id.ddEstado, new String[]{"Pendiente", "En proceso", "Completado"}, 0);
        setupFormButtons(getString(R.string.btn_registrar));
    }
}
