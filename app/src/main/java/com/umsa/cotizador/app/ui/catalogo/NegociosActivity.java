package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.repository.NegocioRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ProductoRepositoryFactory;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.viewmodel.NegocioViewModel;
import com.umsa.cotizador.app.viewmodel.NegocioViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;
import com.umsa.cotizador.app.viewmodel.ProductoViewModelFactory;

import java.util.List;

/** Activity anfitriona del grafo de negocios, catálogo y barra inferior del vendedor (R07–R17). */
public final class NegociosActivity extends AppCompatActivity {
    private NegocioViewModel viewModel;
    private ProductoViewModel productoViewModel;
    private NavController navController;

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

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_negocios);
        navController = host.getNavController();
        configurarBarraInferior(findViewById(R.id.bottomNavVendedor));
    }

    /** Expone el ViewModel de negocios compartido a los fragments del grafo. */
    public NegocioViewModel getViewModel() {
        return viewModel;
    }

    /** Expone el ViewModel de catálogo compartido a los fragments de productos. */
    public ProductoViewModel getProductoViewModel() {
        return productoViewModel;
    }

    private void configurarBarraInferior(BottomNavigationView barra) {
        barra.setSelectedItemId(R.id.nav_vendedor_negocio);
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            if (id == R.id.misProductosFragment || id == R.id.productoFormFragment) {
                barra.getMenu().findItem(R.id.nav_vendedor_catalogo).setChecked(true);
            } else if (id == R.id.negocioFormFragment) {
                barra.getMenu().findItem(R.id.nav_vendedor_ubicacion).setChecked(true);
            } else {
                barra.getMenu().findItem(R.id.nav_vendedor_negocio).setChecked(true);
            }
        });
        barra.setOnItemSelectedListener(item -> manejarTabVendedor(item.getItemId()));
    }

    private boolean manejarTabVendedor(int id) {
        if (id == R.id.nav_vendedor_negocio) {
            navController.popBackStack(R.id.misNegociosFragment, false);
            return true;
        }
        if (id == R.id.nav_vendedor_catalogo || id == R.id.nav_vendedor_reportes) {
            abrirPrimerCatalogo();
            return true;
        }
        if (id == R.id.nav_vendedor_ubicacion) {
            abrirUbicacionPrimerNegocio();
            return true;
        }
        if (id == R.id.nav_vendedor_perfil) {
            startActivity(new Intent(this, AuthActivity.class));
            return true;
        }
        return false;
    }

    private void abrirPrimerCatalogo() {
        List<Negocio> lista = viewModel.getNegocios().getValue();
        if (lista == null || lista.isEmpty()) {
            navController.popBackStack(R.id.misNegociosFragment, false);
            Toast.makeText(this, R.string.negocios_vacio, Toast.LENGTH_SHORT).show();
            return;
        }
        Negocio primero = lista.get(0);
        Bundle args = new Bundle();
        args.putString(MisProductosFragment.ARG_ID_NEGOCIO, primero.getId());
        args.putString(MisProductosFragment.ARG_NOMBRE_NEGOCIO, primero.getNombre());
        navController.popBackStack(R.id.misNegociosFragment, false);
        navController.navigate(R.id.action_mis_negocios_to_productos, args);
    }

    private void abrirUbicacionPrimerNegocio() {
        List<Negocio> lista = viewModel.getNegocios().getValue();
        Bundle args = new Bundle();
        if (lista != null && !lista.isEmpty()) {
            Negocio n = lista.get(0);
            args.putString(NegocioFormFragment.ARG_ID, n.getId());
            args.putString(NegocioFormFragment.ARG_NOMBRE, n.getNombre());
            args.putString(NegocioFormFragment.ARG_DESCRIPCION, n.getDescripcion());
            args.putString(NegocioFormFragment.ARG_DIRECCION, n.getDireccion());
            args.putString(NegocioFormFragment.ARG_LATITUD, n.getLatitud().toPlainString());
            args.putString(NegocioFormFragment.ARG_LONGITUD, n.getLongitud().toPlainString());
        }
        navController.popBackStack(R.id.misNegociosFragment, false);
        navController.navigate(R.id.action_mis_negocios_to_form, args);
    }
}
