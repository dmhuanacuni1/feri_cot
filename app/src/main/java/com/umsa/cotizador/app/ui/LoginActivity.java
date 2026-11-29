package com.umsa.cotizador.app.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.SesionManager;

/**
 * Pantalla de acceso. Hoy usa una sesión local de demostración;
 * el siguiente incremento sustituye este formulario por el Universal Login de Auth0.
 */
public final class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        TextView aviso = findViewById(R.id.tvAvisoAuth0);
        aviso.setText(Configuracion.hayAuth0()
                ? "Auth0 configurado. Conectaremos el flujo OIDC en el siguiente incremento."
                : "Modo demostración: usa cualquier correo y contraseña para continuar.");

        EditText correo = findViewById(R.id.etCorreo);
        EditText clave = findViewById(R.id.etClave);
        findViewById(R.id.btnIngresar).setOnClickListener(v -> {
            if (correo.getText().toString().trim().isEmpty() || clave.getText().length() < 4) {
                Toast.makeText(this, "Completa correo y contraseña (mínimo 4 caracteres)", Toast.LENGTH_SHORT).show();
                return;
            }
            SesionManager.iniciarSesionDemo(this, correo.getText().toString().trim());
            setResult(RESULT_OK);
            finish();
        });
        Button cancelar = findViewById(R.id.btnCancelarLogin);
        cancelar.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }
}
