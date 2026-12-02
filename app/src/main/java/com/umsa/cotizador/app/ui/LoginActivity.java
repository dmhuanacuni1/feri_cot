package com.umsa.cotizador.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.auth.AuthManager;
import com.umsa.cotizador.app.data.SesionManager;

/** Universal Login con Auth0 (PKCE). Si no hay configuración, conserva el modo demostración. */
public final class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        TextView aviso = findViewById(R.id.tvAvisoAuth0);
        EditText correo = findViewById(R.id.etCorreo);
        EditText clave = findViewById(R.id.etClave);
        Button botonAuth0 = findViewById(R.id.btnAuth0);
        Button botonDemo = findViewById(R.id.btnIngresar);

        if (AuthManager.disponible()) {
            aviso.setText("Acceso con Auth0. El token se envía a Supabase como JWT.");
            correo.setVisibility(View.GONE);
            clave.setVisibility(View.GONE);
            botonDemo.setVisibility(View.GONE);
            botonAuth0.setVisibility(View.VISIBLE);
            botonAuth0.setOnClickListener(v -> AuthManager.iniciarSesion(this,
                    () -> {
                        setResult(RESULT_OK);
                        finish();
                    },
                    mensaje -> Toast.makeText(this, "No se pudo iniciar sesión: " + mensaje,
                            Toast.LENGTH_LONG).show()));
        } else {
            aviso.setText("Auth0 no configurado. Modo demostración local.");
            botonAuth0.setVisibility(View.GONE);
            botonDemo.setOnClickListener(v -> {
                if (correo.getText().toString().trim().isEmpty() || clave.getText().length() < 4) {
                    Toast.makeText(this, "Completa correo y contraseña (mínimo 4 caracteres)",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                SesionManager.iniciarSesionDemo(this, correo.getText().toString().trim());
                setResult(RESULT_OK);
                finish();
            });
        }

        findViewById(R.id.btnCancelarLogin).setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }
}
