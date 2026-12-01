package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;

import java.util.ArrayList;

/** Comparativa de precios del mismo producto entre puestos activos (R22–R25). */
public final class ComparacionFragment extends Fragment
        implements ResultadoBusquedaAdapter.OnResultadoClickListener {
    /** Argumento con el UUID del producto a comparar. */
    public static final String ARG_ID_PRODUCTO = "id_producto";
    /** Argumento con el nombre del producto a comparar. */
    public static final String ARG_NOMBRE_PRODUCTO = "nombre_producto";

    private ComparacionViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private ResultadoBusquedaAdapter adapter;
    private TextView titulo;
    private TextView subtitulo;
    private TextView minimo;
    private TextView maximo;
    private TextView ahorro;
    private View cardResumen;
    private TextView vacio;
    private String idProducto = "";
    private String nombreProducto = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_comparacion, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        BusquedaActivity actividad = (BusquedaActivity) requireActivity();
        viewModel = actividad.getComparacionViewModel();
        listaDeseosViewModel = actividad.getListaDeseosViewModel();
        leerArgumentos();

        titulo = vista.findViewById(R.id.tvTituloComparacion);
        subtitulo = vista.findViewById(R.id.tvSubtituloComparacion);
        minimo = vista.findViewById(R.id.tvMinimoComparacion);
        maximo = vista.findViewById(R.id.tvMaximoComparacion);
        ahorro = vista.findViewById(R.id.tvAhorroComparacion);
        cardResumen = vista.findViewById(R.id.cardResumenComparacion);
        vacio = vista.findViewById(R.id.tvVacioComparacion);
        ProgressBar progreso = vista.findViewById(R.id.pbComparacion);

        if (!nombreProducto.isEmpty()) {
            titulo.setText(nombreProducto);
        }

        RecyclerView lista = vista.findViewById(R.id.rvComparacionOfertas);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ResultadoBusquedaAdapter(new ArrayList<>(), this, false);
        lista.setAdapter(adapter);

        configurarOrden(vista.findViewById(R.id.actvOrdenComparacion));
        vista.findViewById(R.id.btnMapaComparacion).setOnClickListener(v -> abrirMapa(idProducto));

        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            if (cargando) {
                vacio.setVisibility(View.GONE);
            }
        });
        viewModel.getResumen().observe(getViewLifecycleOwner(), datos -> mostrarResumen(datos));
        viewModel.comparar(idProducto, nombreProducto);
    }

    /** Lee el identificador y nombre del producto desde los argumentos. */
    private void leerArgumentos() {
        Bundle argumentos = getArguments();
        if (argumentos == null) {
            return;
        }
        idProducto = argumentos.getString(ARG_ID_PRODUCTO, "");
        nombreProducto = argumentos.getString(ARG_NOMBRE_PRODUCTO, "");
    }

    /** Configura el selector de ordenamiento por precio. */
    private void configurarOrden(AutoCompleteTextView selector) {
        ArrayAdapter<CharSequence> adapterOrden = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.ordenes_precio,
                android.R.layout.simple_dropdown_item_1line);
        selector.setAdapter(adapterOrden);
        selector.setText(adapterOrden.getItem(0), false);
        selector.setOnItemClickListener((parent, view, position, id) -> viewModel.cambiarOrden(
                position == 1
                        ? FiltroBusqueda.ORDEN_PRECIO_DESC
                        : FiltroBusqueda.ORDEN_PRECIO_ASC));
    }

    /** Actualiza el resumen de precios, ahorro y ofertas en la UI. */
    private void mostrarResumen(ResumenComparacion resumen) {
        if (resumen == null) {
            return;
        }
        if (!resumen.getNombreProducto().isEmpty()) {
            titulo.setText(resumen.getNombreProducto());
        }
        adapter.submit(resumen.getOfertas());

        boolean sinOfertas = resumen.getOfertas().isEmpty();
        boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        cardResumen.setVisibility(sinOfertas ? View.GONE : View.VISIBLE);
        vacio.setVisibility(sinOfertas && !cargando ? View.VISIBLE : View.GONE);

        if (sinOfertas) {
            subtitulo.setText("");
            return;
        }
        subtitulo.setText(getString(R.string.comparacion_subtitulo_puestos,
                resumen.getTotalPuestos()));
        minimo.setText(getString(R.string.comparacion_precio_minimo,
                Formato.dinero(resumen.getPrecioMinimo().doubleValue())));
        maximo.setText(getString(R.string.comparacion_precio_maximo,
                Formato.dinero(resumen.getPrecioMaximo().doubleValue())));
        ahorro.setText(resumen.hayAhorro()
                ? getString(R.string.comparacion_ahorro,
                Formato.dinero(resumen.getAhorroMaximo().doubleValue()))
                : getString(R.string.comparacion_sin_ahorro));
    }

    private void abrirMapa(String productoId) {
        Intent intent = new Intent(requireContext(), MapaActivity.class);
        intent.putExtra(MapaActivity.EXTRA_ID_PRODUCTO, productoId);
        intent.putExtra(MapaActivity.EXTRA_NOMBRE_PRODUCTO, nombreProducto);
        startActivity(intent);
    }

    @Override
    public void onDetalle(ResultadoBusqueda resultado) {
        abrirMapa(resultado.getPublicacion().getProducto().getId());
    }

    @Override
    public void onComparar(ResultadoBusqueda resultado) {
        // Ya estamos en la vista comparativa de este producto.
    }

    @Override
    public void onVerMapa(ResultadoBusqueda resultado) {
        abrirMapa(resultado.getPublicacion().getProducto().getId());
    }

    @Override
    public void onAgregarDeseo(ResultadoBusqueda resultado) {
        listaDeseosViewModel.agregar(resultado.getPublicacion());
    }
}
