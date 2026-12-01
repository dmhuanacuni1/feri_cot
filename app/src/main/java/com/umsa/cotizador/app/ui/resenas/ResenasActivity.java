package com.umsa.cotizador.app.ui.resenas;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.ResenasRepositoryFactory;
import com.umsa.cotizador.app.viewmodel.ResenasViewModel;
import com.umsa.cotizador.app.viewmodel.ResenasViewModelFactory;

/**
 * Activity anfitriona de calificaciones, comentarios y reportes de puestos
 * para compradores (Módulo 11).
 */
public final class ResenasActivity extends AppCompatActivity {
    /** Extra obligatorio con el UUID del producto valorado. */
    public static final String EXTRA_ID_PRODUCTO = "id_producto";
    /** Extra opcional con el UUID de la publicación consultada. */
    public static final String EXTRA_ID_PUBLICACION = "id_publicacion";
    /** Extra opcional con el UUID del negocio para reportes. */
    public static final String EXTRA_ID_NEGOCIO = "id_negocio";
    /** Extra opcional con el nombre visible del producto. */
    public static final String EXTRA_NOMBRE_PRODUCTO = "nombre_producto";
    /** Extra opcional con el nombre visible del negocio. */
    public static final String EXTRA_NOMBRE_NEGOCIO = "nombre_negocio";

    private ResenasViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resenas);
        viewModel = new ViewModelProvider(this,
                new ResenasViewModelFactory(ResenasRepositoryFactory.crear(this)))
                .get(ResenasViewModel.class);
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

    /** Expone el ViewModel de reseñas compartido con el fragment anfitrión. */
    public ResenasViewModel getViewModel() {
        return viewModel;
    }
}
