package com.umsa.cotizador.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.SesionManager;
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
 * Adapta su barra inferior y destino según el rol activo (Comprador, Vendedor o Administrador).
 */
public final class AuthActivity extends AppCompatActivity {
    /** Extra opcional para volver al buscador después de exigir acceso. */
    public static final String EXTRA_DESTINO = "destino";
    /** Valor del extra que indica que hay que retomar la búsqueda. */
    public static final String DESTINO_BUSCAR = "buscar";
    /** Extra booleano para regresar a la pantalla origen tras autenticar con éxito. */
    public static final String EXTRA_RETORNO = "retorno_contextual";
    /** Extra con el rol solicitado al registrarse o iniciar sesión. */
    public static final String EXTRA_ROL_SOLICITADO = "rol_solicitado";

    private UsuarioViewModel viewModel;
    private BottomNavigationView bottomNav;
    private View dividerBottom;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
        viewModel = new ViewModelProvider(this,
                new UsuarioViewModelFactory(UsuarioRepositoryFactory.crear(this)))
                .get(UsuarioViewModel.class);

        bottomNav = findViewById(R.id.bottomNavPerfil);
        dividerBottom = findViewById(R.id.dividerBottomPerfil);
        actualizarBarraPorRol(resolverRolInicial());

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

    @Nullable
    private String resolverRolInicial() {
        if (SesionManager.estaAutenticado(this)) {
            return SesionManager.getRol(this);
        }
        return getIntent().getStringExtra(EXTRA_ROL_SOLICITADO);
    }

    private void actualizarBarraPorRol(@Nullable String rol) {
        boolean autenticado = SesionManager.estaAutenticado(this);
        if (!autenticado && (Rol.VENDEDOR.equals(rol) || Rol.ADMINISTRADOR.equals(rol))) {
            dividerBottom.setVisibility(View.GONE);
            bottomNav.setVisibility(View.GONE);
            return;
        }
        dividerBottom.setVisibility(View.VISIBLE);
        bottomNav.setVisibility(View.VISIBLE);
        if (autenticado && Rol.VENDEDOR.equals(rol)) {
            configurarBarraVendedor();
        } else if (autenticado && Rol.ADMINISTRADOR.equals(rol)) {
            configurarBarraAdmin();
        } else {
            bottomNav.setOnItemSelectedListener(null);
            bottomNav.getMenu().clear();
            bottomNav.inflateMenu(R.menu.menu_bottom_comprador);
            NavegacionCompradorHelper.configurarSecundaria(this, bottomNav, R.id.nav_perfil);
        }
    }

    private void configurarBarraVendedor() {
        bottomNav.setOnItemSelectedListener(null);
        bottomNav.getMenu().clear();
        bottomNav.inflateMenu(R.menu.menu_bottom_vendedor);
        bottomNav.setSelectedItemId(R.id.nav_vendedor_perfil);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_vendedor_perfil) {
                return true;
            }
            Intent intent = new Intent(this, NegociosActivity.class);
            intent.putExtra(NegociosActivity.EXTRA_SECCION, id);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return true;
        });
    }

    private void configurarBarraAdmin() {
        bottomNav.setOnItemSelectedListener(null);
        bottomNav.getMenu().clear();
        bottomNav.inflateMenu(R.menu.menu_bottom_admin);
        bottomNav.setSelectedItemId(R.id.nav_admin_perfil);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_admin_perfil) {
                return true;
            }
            Intent intent = new Intent(this, AdministracionActivity.class);
            intent.putExtra(AdministracionActivity.EXTRA_SECCION, id);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return true;
        });
    }

    private void manejarUsuarioAutenticado(Usuario usuario) {
        if (getIntent().getBooleanExtra(EXTRA_RETORNO, false)) {
            setResult(RESULT_OK);
            finish();
            return;
        }
        String rolSolicitado = getIntent().getStringExtra(EXTRA_ROL_SOLICITADO);
        if (rolSolicitado != null && !rolSolicitado.isEmpty()) {
            abrirSegunRol(usuario);
            return;
        }
        actualizarBarraPorRol(usuario.getRol());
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

    /** Reinicia el flujo en la portada principal después de cerrar sesión. */
    public void cerrarYReiniciarInicio() {
        Intent intent = new Intent(this, BusquedaActivity.class);
        intent.putExtra(BusquedaActivity.EXTRA_DESTINO, BusquedaActivity.DESTINO_INICIO);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** RBAC de la interfaz: cada rol entra exclusivamente a su panel. */
    public void abrirSegunRol(Usuario usuario) {
        if (DESTINO_BUSCAR.equals(getIntent().getStringExtra(EXTRA_DESTINO))
                && Rol.COMPRADOR.equals(usuario.getRol())) {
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
        Intent intent = new Intent(this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** Expone el ViewModel compartido a los fragments del grafo. */
    public UsuarioViewModel getViewModel() {
        return viewModel;
    }
}
