package com.umsa.cotizador.app.ui.admin;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.AdminRepositoryFactory;
import com.umsa.cotizador.app.viewmodel.AdminViewModel;
import com.umsa.cotizador.app.viewmodel.AdminViewModelFactory;

/**
 * Activity anfitriona del panel administrativo de negocios, veracidad,
 * usuarios y reportes (R34–R36).
 */
public final class AdministracionActivity extends AppCompatActivity {
    private AdminViewModel viewModel;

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
    }

    /** Expone el ViewModel administrativo compartido a los fragments del grafo. */
    public AdminViewModel getViewModel() {
        return viewModel;
    }
}
