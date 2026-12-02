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
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.NegocioRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ProductoRepositoryFactory;
import com.umsa.cotizador.app.data.repository.UsuarioRepositoryFactory;
import com.umsa.cotizador.app.ui.admin.AdministracionActivity;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.viewmodel.NegocioViewModel;
import com.umsa.cotizador.app.viewmodel.NegocioViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;
import com.umsa.cotizador.app.viewmodel.ProductoViewModelFactory;

import java.util.List;

/** Activity anfitriona del grafo de negocios, catálogo y barra inferior del vendedor (R07–R17). */
public final class NegociosActivity extends AppCompatActivity {
    /** Extra opcional para abrir una pestaña específica del vendedor al volver de Perfil. */
    public static final String EXTRA_SECCION = "seccion_vendedor";
    /** Valor para abrir el listado de negocios del vendedor. */
    public static final int SECCION_NEGOCIO = R.id.nav_vendedor_negocio;
    /** Valor para abrir el catálogo de productos del primer negocio. */
    public static final int SECCION_CATALOGO = R.id.nav_vendedor_catalogo;
    /** Valor para abrir el selector de ubicación del puesto. */
    public static final int SECCION_UBICACION = R.id.nav_vendedor_ubicacion;

    private NegocioViewModel viewModel;
    private ProductoViewModel productoViewModel;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!validarAccesoVendedor()) {
            return;
        }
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
        sincronizarIdUsuarioSiFalta();
        aplicarSeccionInicial(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        aplicarSeccionInicial(intent);
    }

    private boolean validarAccesoVendedor() {
        if (!SesionManager.estaAutenticado(this)) {
            Intent intent = new Intent(this, AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_ROL_SOLICITADO, Rol.VENDEDOR);
            startActivity(intent);
            finish();
            return false;
        }
        String rol = SesionManager.getRol(this);
        if (Rol.ADMINISTRADOR.equals(rol)) {
            startActivity(new Intent(this, AdministracionActivity.class));
            finish();
            return false;
        }
        if (!Rol.VENDEDOR.equals(rol)) {
            startActivity(new Intent(this, BusquedaActivity.class));
            finish();
            return false;
        }
        return true;
    }

    private void sincronizarIdUsuarioSiFalta() {
        if (!SesionManager.getIdUsuario(this).isEmpty()) {
            return;
        }
        UsuarioRepositoryFactory.crear(this).seleccionarRolDirecto(Rol.VENDEDOR,
                new Callback<Usuario>() {
                    @Override
                    public void onExito(Usuario dato) {
                        viewModel.cargarPropios();
                    }

                    @Override
                    public void onError(String mensaje) {
                        Toast.makeText(NegociosActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void aplicarSeccionInicial(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_SECCION)) {
            return;
        }
        int seccion = intent.getIntExtra(EXTRA_SECCION, SECCION_NEGOCIO);
        if (seccion != SECCION_NEGOCIO) {
            BottomNavigationView barra = findViewById(R.id.bottomNavVendedor);
            barra.setSelectedItemId(seccion);
        }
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
            return false;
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
