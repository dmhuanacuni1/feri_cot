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
import com.umsa.cotizador.app.data.repository.AdminRepositoryFactory;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.viewmodel.AdminViewModel;
import com.umsa.cotizador.app.viewmodel.AdminViewModelFactory;

/**
 * Activity anfitriona del panel administrativo de negocios, veracidad,
 * usuarios, reportes e informes PDF con barra inferior (R34–R36, Mod 10).
 */
public final class AdministracionActivity extends AppCompatActivity {
    private AdminViewModel viewModel;
    private NavController navController;
    private final MutableLiveData<Integer> seccionSolicitada = new MutableLiveData<>(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        configurarBarraInferior(findViewById(R.id.bottomNavAdmin));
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
                return true;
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
