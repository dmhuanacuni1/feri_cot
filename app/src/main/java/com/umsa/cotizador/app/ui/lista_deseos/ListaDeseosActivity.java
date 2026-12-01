package com.umsa.cotizador.app.ui.lista_deseos;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepositoryFactory;
import com.umsa.cotizador.app.ui.common.NavegacionCompradorHelper;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModelFactory;

/** Activity anfitriona del grafo de Lista de Deseos y cotización en PDF (R26–R29). */
public final class ListaDeseosActivity extends AppCompatActivity {
    private ListaDeseosViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_deseos);
        NavegacionCompradorHelper.configurarSecundaria(
                this, findViewById(R.id.bottomNavDeseos), R.id.nav_deseos);
        viewModel = new ViewModelProvider(this,
                new ListaDeseosViewModelFactory(ListaDeseosRepositoryFactory.crear(this)))
                .get(ListaDeseosViewModel.class);
        viewModel.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Expone el ViewModel compartido a los fragments del grafo de Lista de Deseos. */
    public ListaDeseosViewModel getViewModel() {
        return viewModel;
    }
}
