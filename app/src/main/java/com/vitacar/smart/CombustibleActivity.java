package com.vitacar.smart;

import android.os.Bundle;

public class CombustibleActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_combustible);
        setupTopBar(getString(R.string.title_combustible));
        setupDate(R.id.etFecha);
        setupFormButtons(getString(R.string.btn_registrar));
    }
}
