package com.vitacar.smart;

import android.os.Bundle;

public class LlegadaActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_llegada);
        setupTopBar(getString(R.string.title_llegada));
        setupDate(R.id.etFecha);
        setupTimePicker();
        setupFormButtons(getString(R.string.btn_registrar_llegada));
    }
}
