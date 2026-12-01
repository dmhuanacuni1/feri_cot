package com.umsa.cotizador.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.UsuarioRepositoryFactory;
import com.umsa.cotizador.app.ui.admin.AdministracionActivity;
import com.umsa.cotizador.app.ui.catalogo.BusquedaActivity;
import com.umsa.cotizador.app.ui.catalogo.NegociosActivity;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModelFactory;

/**
 * Activity anfitriona del grafo de navegación de autenticación (R01–R06).
 * Solo enruta según el rol efectivo; la lógica vive en el repositorio y el ViewModel.
 */
public final class AuthActivity extends AppCompatActivity {
    /** Extra opcional para volver al buscador después de exigir acceso. */
    public static final String EXTRA_DESTINO = "destino";
    /** Valor del extra que indica que hay que retomar la búsqueda. */
    public static final String DESTINO_BUSCAR = "buscar";

    private UsuarioViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
        viewModel = new ViewModelProvider(this,
                new UsuarioViewModelFactory(UsuarioRepositoryFactory.crear(this)))
                .get(UsuarioViewModel.class);

        viewModel.getUsuario().observe(this, usuario -> {
            if (usuario != null) navegarAPerfil();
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

    /** Muestra el perfil cuando hay sesión, sin repetir la navegación. */
    private void navegarAPerfil() {
        NavController controlador = Navigation.findNavController(this, R.id.nav_host_auth);
        NavDestination actual = controlador.getCurrentDestination();
        if (actual != null && actual.getId() == R.id.loginFragment) {
            controlador.navigate(R.id.action_login_to_perfil);
        }
    }

    /** Acceso libre al catálogo: no crea ni guarda credenciales. */
    public void continuarAnonimo() {
        startActivity(new Intent(this, BusquedaActivity.class));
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
