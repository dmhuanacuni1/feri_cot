package com.umsa.cotizador.app.ui.catalogo;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.NegocioRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ProductoRepositoryFactory;
import com.umsa.cotizador.app.viewmodel.NegocioViewModel;
import com.umsa.cotizador.app.viewmodel.NegocioViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;
import com.umsa.cotizador.app.viewmodel.ProductoViewModelFactory;

/** Activity anfitriona del grafo de negocios y catálogo del vendedor (R07–R17). */
public final class NegociosActivity extends AppCompatActivity {
    private NegocioViewModel viewModel;
    private ProductoViewModel productoViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_negocios);
        viewModel = new ViewModelProvider(this,
                new NegocioViewModelFactory(NegocioRepositoryFactory.crear(this)))
                .get(NegocioViewModel.class);
        productoViewModel = new ViewModelProvider(this,
                new ProductoViewModelFactory(ProductoRepositoryFactory.crear(this)))
                .get(ProductoViewModel.class);
        viewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
        productoViewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Expone el ViewModel de negocios compartido a los fragments del grafo. */
    public NegocioViewModel getViewModel() {
        return viewModel;
    }

    /** Expone el ViewModel de catálogo compartido a los fragments de productos. */
    public ProductoViewModel getProductoViewModel() {
        return productoViewModel;
    }
}
