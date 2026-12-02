package com.umsa.cotizador.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.repository.AdminRepositoryFactory;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.ui.catalogo.BusquedaActivity;
import com.umsa.cotizador.app.ui.catalogo.NegociosActivity;
import com.umsa.cotizador.app.viewmodel.AdminViewModel;
import com.umsa.cotizador.app.viewmodel.AdminViewModelFactory;

/**
 * Activity anfitriona del panel administrativo de negocios, veracidad,
 * usuarios, reportes e informes PDF con barra inferior (R34–R36, Mod 10).
 */
public final class AdministracionActivity extends AppCompatActivity {
    /** Extra opcional con la pestaña a mostrar al regresar desde Perfil. */
    public static final String EXTRA_SECCION = "seccion_admin";
    /** Valor para enfocar la vista general de supervisión. */
    public static final int SECCION_PANEL = R.id.nav_admin_panel;
    /** Valor para enfocar moderación de tiendas/negocios. */
    public static final int SECCION_TIENDAS = R.id.nav_admin_tiendas;
    /** Valor para enfocar gestión de usuarios y roles. */
    public static final int SECCION_USUARIOS = R.id.nav_admin_usuarios;
    /** Valor para enfocar reportes de veracidad. */
    public static final int SECCION_REPORTES = R.id.nav_admin_reportes;

    private AdminViewModel viewModel;
    private NavController navController;
    private BottomNavigationView bottomNav;
    private final MutableLiveData<Integer> seccionSolicitada = new MutableLiveData<>(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!validarAccesoAdmin()) {
            return;
        }
        setContentView(R.layout.activity_administracion);
        viewModel = new ViewModelProvider(this,
                new AdminViewModelFactory(AdminRepositoryFactory.crear(this)))
                .get(AdminViewModel.class);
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

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_admin);
        navController = host.getNavController();
        bottomNav = findViewById(R.id.bottomNavAdmin);
        configurarBarraInferior(bottomNav);
        aplicarSeccionInicial(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        aplicarSeccionInicial(intent);
    }

    private boolean validarAccesoAdmin() {
        if (!SesionManager.estaAutenticado(this)) {
            Intent intent = new Intent(this, AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_ROL_SOLICITADO, Rol.ADMINISTRADOR);
            startActivity(intent);
            finish();
            return false;
        }
        String rol = SesionManager.getRol(this);
        if (Rol.VENDEDOR.equals(rol)) {
            startActivity(new Intent(this, NegociosActivity.class));
            finish();
            return false;
        }
        if (!Rol.ADMINISTRADOR.equals(rol)) {
            startActivity(new Intent(this, BusquedaActivity.class));
            finish();
            return false;
        }
        return true;
    }

    private void aplicarSeccionInicial(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_SECCION) || bottomNav == null) {
            return;
        }
        int seccion = intent.getIntExtra(EXTRA_SECCION, SECCION_PANEL);
        if (seccion != SECCION_PANEL) {
            bottomNav.setSelectedItemId(seccion);
        }
    }

    /** Expone el ViewModel administrativo compartido a los fragments del grafo. */
    public AdminViewModel getViewModel() {
        return viewModel;
    }

    /** Canal observable para sincronizar pestañas entre el BottomNav y {@link AdminPanelFragment}. */
    public MutableLiveData<Integer> getSeccionSolicitada() {
        return seccionSolicitada;
    }

    private void configurarBarraInferior(BottomNavigationView barra) {
        barra.setSelectedItemId(R.id.nav_admin_panel);
        barra.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_admin_perfil) {
                startActivity(new Intent(this, AuthActivity.class));
                return false;
            }
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() == R.id.adminResumenFragment) {
                navController.popBackStack();
            }
            if (id == R.id.nav_admin_panel) {
                seccionSolicitada.setValue(1);
                return true;
            }
            if (id == R.id.nav_admin_tiendas) {
                seccionSolicitada.setValue(0);
                return true;
            }
            if (id == R.id.nav_admin_usuarios) {
                seccionSolicitada.setValue(2);
                return true;
            }
            if (id == R.id.nav_admin_reportes) {
                seccionSolicitada.setValue(3);
                return true;
            }
            return false;
        });
    }
}
