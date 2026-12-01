package com.umsa.cotizador.app.ui.mapa;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepositoryFactory;
import com.umsa.cotizador.app.data.repository.MapaRepositoryFactory;
import com.umsa.cotizador.app.ui.common.NavegacionCompradorHelper;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModelFactory;
import com.umsa.cotizador.app.viewmodel.MapaViewModel;
import com.umsa.cotizador.app.viewmodel.MapaViewModelFactory;

/** Activity anfitriona del mapa de puestos que ofrecen un producto (R30–R33). */
public final class MapaActivity extends AppCompatActivity {
    /** Extra obligatorio con el UUID del producto consultado. */
    public static final String EXTRA_ID_PRODUCTO = "id_producto";
    /** Extra opcional con el nombre del producto consultado. */
    public static final String EXTRA_NOMBRE_PRODUCTO = "nombre_producto";

    private MapaViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mapa);
        NavegacionCompradorHelper.configurarSecundaria(
                this, findViewById(R.id.bottomNavMapa), R.id.nav_mapa);
        viewModel = new ViewModelProvider(this,
                new MapaViewModelFactory(MapaRepositoryFactory.crear(this)))
                .get(MapaViewModel.class);
        listaDeseosViewModel = new ViewModelProvider(this,
                new ListaDeseosViewModelFactory(ListaDeseosRepositoryFactory.crear(this)))
                .get(ListaDeseosViewModel.class);

        viewModel.getError().observe(this, mensaje -> {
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

    /** Expone el ViewModel de marcadores de mapa al fragmento. */
    public MapaViewModel getViewModel() {
        return viewModel;
    }

    /** Expone el ViewModel de lista de deseos para agregar desde el marcador. */
    public ListaDeseosViewModel getListaDeseosViewModel() {
        return listaDeseosViewModel;
    }
}
