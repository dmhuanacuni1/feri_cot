package com.umsa.cotizador.app.ui.catalogo;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.BusquedaRepositoryFactory;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModelFactory;

/** Activity anfitriona del grafo de búsqueda y filtros del comprador (R18–R21). */
public final class BusquedaActivity extends AppCompatActivity {
    private BusquedaViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_busqueda);
        viewModel = new ViewModelProvider(this,
                new BusquedaViewModelFactory(BusquedaRepositoryFactory.crear(this)))
                .get(BusquedaViewModel.class);
        viewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Expone el ViewModel compartido a los fragments del grafo de búsqueda. */
    public BusquedaViewModel getViewModel() {
        return viewModel;
    }
}
