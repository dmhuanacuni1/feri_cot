package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.repository.BusquedaRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ComparacionRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepositoryFactory;
import com.umsa.cotizador.app.data.repository.ResenasRepositoryFactory;
import com.umsa.cotizador.app.data.repository.UsuarioRepositoryFactory;
import com.umsa.cotizador.app.ui.admin.AdministracionActivity;
import com.umsa.cotizador.app.ui.common.NavegacionCompradorHelper;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModel;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModelFactory;
import com.umsa.cotizador.app.viewmodel.ResenasViewModel;
import com.umsa.cotizador.app.viewmodel.ResenasViewModelFactory;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModelFactory;

/** Activity anfitriona del portal del comprador: Inicio, Búsqueda, Detalle y Comparación. */
public final class BusquedaActivity extends AppCompatActivity {
    /** Extra opcional para abrir directamente Inicio o Buscar desde otras pantallas. */
    public static final String EXTRA_DESTINO = "destino_portal";
    /** Valor para enfocar la portada de Inicio. */
    public static final String DESTINO_INICIO = "inicio";
    /** Valor para enfocar la pantalla de Búsqueda. */
    public static final String DESTINO_BUSCAR = "buscar";

    private BusquedaViewModel viewModel;
    private ComparacionViewModel comparacionViewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private ResenasViewModel resenasViewModel;
    private UsuarioViewModel usuarioViewModel;
    private NavController navController;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (redirigirSegunRolActivo()) {
            return;
        }
        setContentView(R.layout.activity_busqueda);
        inicializarViewModels();
        observarMensajes();

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_busqueda);
        navController = host.getNavController();
        bottomNav = findViewById(R.id.bottomNavComprador);
        NavegacionCompradorHelper.configurar(
                this,
                bottomNav,
                R.id.nav_inicio,
                () -> navegarTab(R.id.inicioFragment),
                () -> navegarTab(R.id.busquedaFragment));

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            @IdRes int item = destination.getId() == R.id.inicioFragment
                    ? R.id.nav_inicio : R.id.nav_buscar;
            if (bottomNav.getSelectedItemId() != item) {
                bottomNav.getMenu().findItem(item).setChecked(true);
            }
        });

        manejarDestinoIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        redirigirSegunRolActivo();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!redirigirSegunRolActivo()) {
            manejarDestinoIntent(intent);
        }
    }

    private boolean redirigirSegunRolActivo() {
        if (!SesionManager.estaAutenticado(this)) {
            return false;
        }
        String rol = SesionManager.getRol(this);
        Class<?> destino = null;
        if (Rol.VENDEDOR.equals(rol)) {
            destino = NegociosActivity.class;
        } else if (Rol.ADMINISTRADOR.equals(rol)) {
            destino = AdministracionActivity.class;
        }
        if (destino == null) {
            return false;
        }
        Intent intent = new Intent(this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
        return true;
    }

    /** Expone el ViewModel compartido a los fragments del grafo de búsqueda. */
    public BusquedaViewModel getViewModel() {
        return viewModel;
    }

    /** Expone el ViewModel de comparación compartido en el grafo de búsqueda. */
    public ComparacionViewModel getComparacionViewModel() {
        return comparacionViewModel;
    }

    /** Expone el ViewModel de Lista de Deseos para agregar desde tarjetas y detalle. */
    public ListaDeseosViewModel getListaDeseosViewModel() {
        return listaDeseosViewModel;
    }

    /** Expone el ViewModel de reseñas y calificaciones para el detalle del producto. */
    public ResenasViewModel getResenasViewModel() {
        return resenasViewModel;
    }

    /** Expone el ViewModel de usuario para el estado de sesión en Inicio. */
    public UsuarioViewModel getUsuarioViewModel() {
        return usuarioViewModel;
    }

    private void inicializarViewModels() {
        viewModel = new ViewModelProvider(this,
                new BusquedaViewModelFactory(BusquedaRepositoryFactory.crear(this)))
                .get(BusquedaViewModel.class);
        comparacionViewModel = new ViewModelProvider(this,
                new ComparacionViewModelFactory(ComparacionRepositoryFactory.crear(this)))
                .get(ComparacionViewModel.class);
        listaDeseosViewModel = new ViewModelProvider(this,
                new ListaDeseosViewModelFactory(ListaDeseosRepositoryFactory.crear(this)))
                .get(ListaDeseosViewModel.class);
        resenasViewModel = new ViewModelProvider(this,
                new ResenasViewModelFactory(ResenasRepositoryFactory.crear(this)))
                .get(ResenasViewModel.class);
        usuarioViewModel = new ViewModelProvider(this,
                new UsuarioViewModelFactory(UsuarioRepositoryFactory.crear(this)))
                .get(UsuarioViewModel.class);
    }

    private void observarMensajes() {
        viewModel.getError().observe(this, m -> mostrarError(m));
        comparacionViewModel.getError().observe(this, m -> mostrarError(m));
        listaDeseosViewModel.getError().observe(this, m -> mostrarError(m));
        resenasViewModel.getError().observe(this, m -> mostrarError(m));
        resenasViewModel.getAviso().observe(this, m -> {
            if (m != null && !m.isEmpty()) {
                Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
            }
        });
        listaDeseosViewModel.getAgregado().observe(this, agregado -> {
            if (Boolean.TRUE.equals(agregado)) {
                listaDeseosViewModel.limpiarEventos();
                Toast.makeText(this, R.string.deseos_agregado_ok, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarError(String mensaje) {
        if (mensaje != null && !mensaje.isEmpty()) {
            Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
        }
    }

    private void navegarTab(@IdRes int destinoId) {
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == destinoId) {
            return;
        }
        if (destinoId == R.id.inicioFragment) {
            navController.popBackStack(R.id.inicioFragment, false);
        } else {
            navController.navigate(destinoId);
        }
    }

    private void manejarDestinoIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        if (DESTINO_BUSCAR.equals(intent.getStringExtra(EXTRA_DESTINO))) {
            navegarTab(R.id.busquedaFragment);
        } else if (DESTINO_INICIO.equals(intent.getStringExtra(EXTRA_DESTINO))) {
            navegarTab(R.id.inicioFragment);
        }
    }
}
