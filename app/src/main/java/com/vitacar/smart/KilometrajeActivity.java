package com.vitacar.smart;

import android.os.Bundle;

public class KilometrajeActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kilometraje);
        setupTopBar(getString(R.string.title_kilometraje));
        setupDate(R.id.etFecha);
        setupFormButtons(getString(R.string.btn_registrar));
    }
}
