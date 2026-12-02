package com.umsa.cotizador.app.ui.catalogo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.viewmodel.NegocioViewModel;

import java.util.ArrayList;

/** Lista los puestos del vendedor y abre el formulario de registro o edición. */
public final class MisNegociosFragment extends Fragment implements NegocioAdapter.OnNegocioClickListener {
    private NegocioViewModel viewModel;
    private NegocioAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mis_negocios, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        viewModel = ((NegociosActivity) requireActivity()).getViewModel();

        RecyclerView lista = vista.findViewById(R.id.rvMisNegocios);
        ProgressBar progreso = vista.findViewById(R.id.pbMisNegocios);
        View cardVacio = vista.findViewById(R.id.cardVacioNegocios);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NegocioAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        configurarBotonNuevo(vista);

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando ->
                progreso.setVisibility(Boolean.TRUE.equals(cargando) ? View.VISIBLE : View.GONE));
        viewModel.getNegocios().observe(getViewLifecycleOwner(), datos -> {
            adapter.submit(datos);
            boolean vacio = datos == null || datos.isEmpty();
            cardVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        });
        viewModel.cargarPropios();
    }

    /** Configura el botón nuevo según el rol de la sesión. */
    private void configurarBotonNuevo(View vista) {
        FloatingActionButton boton = vista.findViewById(R.id.fabNuevoNegocio);
        boolean gestiona = viewModel.puedeGestionar();
        boton.setVisibility(gestiona ? View.VISIBLE : View.GONE);
        boton.setOnClickListener(v -> {
            viewModel.limpiarGuardado();
            Navigation.findNavController(vista).navigate(R.id.action_mis_negocios_to_form);
        });
    }

    @Override
    public void onProductos(Negocio negocio) {
        Bundle argumentos = new Bundle();
        argumentos.putString(MisProductosFragment.ARG_ID_NEGOCIO, negocio.getId());
        argumentos.putString(MisProductosFragment.ARG_NOMBRE_NEGOCIO, negocio.getNombre());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_mis_negocios_to_productos, argumentos);
    }

    @Override
    public void onEditar(Negocio negocio) {
        viewModel.limpiarGuardado();
        Bundle argumentos = new Bundle();
        argumentos.putString(NegocioFormFragment.ARG_ID, negocio.getId());
        argumentos.putString(NegocioFormFragment.ARG_NOMBRE, negocio.getNombre());
        argumentos.putString(NegocioFormFragment.ARG_DESCRIPCION, negocio.getDescripcion());
        argumentos.putString(NegocioFormFragment.ARG_DIRECCION, negocio.getDireccion());
        argumentos.putString(NegocioFormFragment.ARG_LATITUD, negocio.getLatitud().toPlainString());
        argumentos.putString(NegocioFormFragment.ARG_LONGITUD, negocio.getLongitud().toPlainString());
        Navigation.findNavController(requireView()).navigate(R.id.action_mis_negocios_to_form, argumentos);
    }

    @Override
    public void onEliminar(Negocio negocio) {
        viewModel.eliminar(negocio.getId());
    }
}
