package com.vitacar.smart;

import android.os.Bundle;

public class FallasActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fallas);
        setupTopBar(getString(R.string.title_fallas));
        setupDate(R.id.etFecha);
        setupFormButtons(getString(R.string.btn_enviar_reporte));
    }
}
