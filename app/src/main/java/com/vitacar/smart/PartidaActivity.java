package com.vitacar.smart;

import android.os.Bundle;

public class PartidaActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_partida);
        setupTopBar(getString(R.string.title_partida));
        setupDate(R.id.etFecha);
        setupTimePicker();
        setupFormButtons(getString(R.string.btn_registrar_partida));
    }
}
