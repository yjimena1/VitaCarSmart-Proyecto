package com.vitacar.smart;

import android.os.Bundle;

public class LoginActivity extends BaseActivity {

    @Override
    protected boolean usaSensores() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Acceso solo visual: no se valida usuario ni contraseña en esta etapa.
        findViewById(R.id.btnIngresar).setOnClickListener(v -> {
            haptic().confirmar();
            goTo(DashboardActivity.class);
            finish();
        });
    }
}
