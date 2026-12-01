package com.umsa.cotizador.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.UsuarioRepositoryFactory;
import com.umsa.cotizador.app.ui.admin.AdministracionActivity;
import com.umsa.cotizador.app.ui.catalogo.BusquedaActivity;
import com.umsa.cotizador.app.ui.catalogo.NegociosActivity;
import com.umsa.cotizador.app.ui.common.NavegacionCompradorHelper;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModelFactory;

/**
 * Activity anfitriona de la autenticación con Auth0 y del perfil del usuario (R01–R06, Mod 09).
 * Soporta registro/acceso directo como Comprador o Vendedor y retorno contextual.
 */
public final class AuthActivity extends AppCompatActivity {
    /** Extra opcional para volver al buscador después de exigir acceso. */
    public static final String EXTRA_DESTINO = "destino";
    /** Valor del extra que indica que hay que retomar la búsqueda. */
    public static final String DESTINO_BUSCAR = "buscar";
    /** Extra booleano para regresar a la pantalla origen tras autenticar con éxito. */
    public static final String EXTRA_RETORNO = "retorno_contextual";
    /** Extra con el rol solicitado al registrarse o iniciar sesión (Comprador o Vendedor). */
    public static final String EXTRA_ROL_SOLICITADO = "rol_solicitado";

    private UsuarioViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
        viewModel = new ViewModelProvider(this,
                new UsuarioViewModelFactory(UsuarioRepositoryFactory.crear(this)))
                .get(UsuarioViewModel.class);

        NavegacionCompradorHelper.configurarSecundaria(
                this, findViewById(R.id.bottomNavPerfil), R.id.nav_perfil);

        viewModel.getUsuario().observe(this, usuario -> {
            if (usuario != null) {
                manejarUsuarioAutenticado(usuario);
            }
        });
        viewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
        viewModel.getAviso().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
            }
        });
        viewModel.restaurarSesion();
    }

    private void manejarUsuarioAutenticado(Usuario usuario) {
        if (getIntent().getBooleanExtra(EXTRA_RETORNO, false)) {
            setResult(RESULT_OK);
            finish();
            return;
        }
        String rolSolicitado = getIntent().getStringExtra(EXTRA_ROL_SOLICITADO);
        if (Rol.VENDEDOR.equals(rolSolicitado) || Rol.COMPRADOR.equals(rolSolicitado)) {
            abrirSegunRol(usuario);
            return;
        }
        navegarAPerfil();
    }

    private void navegarAPerfil() {
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_auth);
        NavController controlador = host.getNavController();
        NavDestination actual = controlador.getCurrentDestination();
        if (actual != null && actual.getId() == R.id.loginFragment) {
            controlador.navigate(R.id.action_login_to_perfil);
        }
    }

    /** Acceso libre al catálogo: no crea ni guarda credenciales. */
    public void continuarAnonimo() {
        Intent intent = new Intent(this, BusquedaActivity.class);
        intent.putExtra(BusquedaActivity.EXTRA_DESTINO, BusquedaActivity.DESTINO_BUSCAR);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /** RBAC de la interfaz: cada rol entra a su panel. */
    public void abrirSegunRol(Usuario usuario) {
        if (DESTINO_BUSCAR.equals(getIntent().getStringExtra(EXTRA_DESTINO))) {
            continuarAnonimo();
            return;
        }
        Class<?> destino;
        if (Rol.ADMINISTRADOR.equals(usuario.getRol())) {
            destino = AdministracionActivity.class;
        } else if (Rol.VENDEDOR.equals(usuario.getRol())) {
            destino = NegociosActivity.class;
        } else {
            destino = BusquedaActivity.class;
        }
        startActivity(new Intent(this, destino));
        finish();
    }

    /** Expone el ViewModel compartido a los fragments del grafo. */
    public UsuarioViewModel getViewModel() {
        return viewModel;
    }
}
