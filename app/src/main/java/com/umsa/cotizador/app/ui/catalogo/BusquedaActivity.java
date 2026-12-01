package com.umsa.cotizador.app.ui.catalogo;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.BusquedaRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ComparacionRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepositoryFactory;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModel;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModelFactory;

/** Activity anfitriona del grafo de búsqueda y comparación del comprador (R18–R29). */
public final class BusquedaActivity extends AppCompatActivity {
    private BusquedaViewModel viewModel;
    private ComparacionViewModel comparacionViewModel;
    private ListaDeseosViewModel listaDeseosViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_busqueda);
        viewModel = new ViewModelProvider(this,
                new BusquedaViewModelFactory(BusquedaRepositoryFactory.crear(this)))
                .get(BusquedaViewModel.class);
        comparacionViewModel = new ViewModelProvider(this,
                new ComparacionViewModelFactory(ComparacionRepositoryFactory.crear(this)))
                .get(ComparacionViewModel.class);
        listaDeseosViewModel = new ViewModelProvider(this,
                new ListaDeseosViewModelFactory(ListaDeseosRepositoryFactory.crear(this)))
                .get(ListaDeseosViewModel.class);
        viewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
        comparacionViewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
        listaDeseosViewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
        listaDeseosViewModel.getAgregado().observe(this, agregado -> {
            if (Boolean.TRUE.equals(agregado)) {
                listaDeseosViewModel.limpiarEventos();
                Toast.makeText(this, R.string.deseos_agregado_ok, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Expone el ViewModel compartido a los fragments del grafo de búsqueda. */
    public BusquedaViewModel getViewModel() {
        return viewModel;
    }

    /** Expone el ViewModel de comparación compartido en el grafo de búsqueda. */
    public ComparacionViewModel getComparacionViewModel() {
        return comparacionViewModel;
    }

    /** Expone el ViewModel de lista de deseos para agregar publicaciones desde resultados. */
    public ListaDeseosViewModel getListaDeseosViewModel() {
        return listaDeseosViewModel;
    }
}
