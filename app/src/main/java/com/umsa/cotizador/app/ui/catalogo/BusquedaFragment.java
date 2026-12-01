package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pantalla de búsqueda por producto, filtros opcionales y chips de ordenamiento (R18–R21). */
public final class BusquedaFragment extends Fragment
        implements ResultadoBusquedaAdapter.OnResultadoClickListener {
    /** Argumento opcional con texto de búsqueda inicial desde Inicio. */
    public static final String ARG_CONSULTA = "consulta_inicial";
    /** Argumento opcional con UUID de categoría seleccionada desde Inicio. */
    public static final String ARG_CATEGORIA_ID = "categoria_inicial";

    private final List<Categoria> opcionesCategorias = new ArrayList<>();
    private BusquedaViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private ResultadoBusquedaAdapter adapter;
    private EditText campoBuscar;
    private AutoCompleteTextView selectorCategoria;
    private EditText campoMinimo;
    private EditText campoMaximo;
    private Chip chipMenor;
    private Chip chipMayor;
    private Chip chipStock;
    private TextView textoVacio;
    private String idCategoriaSeleccionada;
    private String ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_ASC;
    private boolean soloConStock;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_busqueda, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        BusquedaActivity actividad = (BusquedaActivity) requireActivity();
        viewModel = actividad.getViewModel();
        listaDeseosViewModel = actividad.getListaDeseosViewModel();

        campoBuscar = vista.findViewById(R.id.etBuscarProducto);
        selectorCategoria = vista.findViewById(R.id.actvFiltroCategoria);
        campoMinimo = vista.findViewById(R.id.etPrecioMinimo);
        campoMaximo = vista.findViewById(R.id.etPrecioMaximo);
        chipMenor = vista.findViewById(R.id.chipOrdenMenor);
        chipMayor = vista.findViewById(R.id.chipOrdenMayor);
        chipStock = vista.findViewById(R.id.chipSoloStock);
        textoVacio = vista.findViewById(R.id.tvVacioBusqueda);
        ProgressBar progreso = vista.findViewById(R.id.pbBusqueda);
        MaterialButton cargarMas = vista.findViewById(R.id.btnCargarMasBusqueda);

        RecyclerView lista = vista.findViewById(R.id.rvResultadosBusqueda);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ResultadoBusquedaAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        leerArgumentosIniciales();
        configurarChips();
        configurarAcciones(vista, cargarMas);

        viewModel.getCategorias().observe(getViewLifecycleOwner(),
                datos -> actualizarCategorias(datos));
        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            actualizarVacio(adapter.getItemCount() == 0 && !cargando);
        });
        viewModel.getResultados().observe(getViewLifecycleOwner(),
                datos -> mostrarResultados(datos));
        viewModel.getHayMas().observe(getViewLifecycleOwner(),
                hay -> cargarMas.setVisibility(Boolean.TRUE.equals(hay) ? View.VISIBLE : View.GONE));
        viewModel.getCargandoMas().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            cargarMas.setEnabled(!activo);
            cargarMas.setText(activo ? R.string.busqueda_cargando_mas : R.string.busqueda_cargar_mas);
        });

        viewModel.cargarCategorias();
        ejecutarBusqueda();
    }

    private void leerArgumentosIniciales() {
        Bundle args = getArguments();
        if (args == null) {
            return;
        }
        String consulta = args.getString(ARG_CONSULTA, "");
        if (!consulta.isEmpty()) {
            campoBuscar.setText(consulta);
        }
        String cat = args.getString(ARG_CATEGORIA_ID, "");
        if (!cat.isEmpty()) {
            idCategoriaSeleccionada = cat;
        }
    }

    private void configurarChips() {
        chipMenor.setOnClickListener(v -> {
            chipMenor.setChecked(true);
            chipMayor.setChecked(false);
            ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_ASC;
            viewModel.cambiarOrden(ordenSeleccionado);
        });
        chipMayor.setOnClickListener(v -> {
            chipMayor.setChecked(true);
            chipMenor.setChecked(false);
            ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_DESC;
            viewModel.cambiarOrden(ordenSeleccionado);
        });
        chipStock.setOnCheckedChangeListener((btn, checked) -> {
            soloConStock = checked;
            mostrarResultados(viewModel.getResultados().getValue());
        });
    }

    private void configurarAcciones(View vista, MaterialButton cargarMas) {
        vista.findViewById(R.id.btnEjecutarBusqueda).setOnClickListener(v -> ejecutarBusqueda());
        cargarMas.setOnClickListener(v -> viewModel.cargarMas());

        campoBuscar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                ejecutarBusqueda();
                return true;
            }
            return false;
        });
    }

    private void actualizarCategorias(List<Categoria> datos) {
        opcionesCategorias.clear();
        opcionesCategorias.add(new Categoria("", getString(R.string.busqueda_todas_categorias), ""));
        if (datos != null) {
            opcionesCategorias.addAll(datos);
        }
        ArrayAdapter<Categoria> adapterCat = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                opcionesCategorias);
        selectorCategoria.setAdapter(adapterCat);
        Categoria seleccionada = buscarCategoria(idCategoriaSeleccionada);
        selectorCategoria.setText(seleccionada.getNombre(), false);
        selectorCategoria.setOnItemClickListener((parent, view, position, id) -> {
            Categoria elegida = opcionesCategorias.get(position);
            idCategoriaSeleccionada = elegida.getId().isEmpty() ? null : elegida.getId();
            ejecutarBusqueda();
        });
    }

    private Categoria buscarCategoria(@Nullable String id) {
        if (id != null && !id.isEmpty()) {
            for (Categoria c : opcionesCategorias) {
                if (id.equals(c.getId())) {
                    return c;
                }
            }
        }
        return opcionesCategorias.get(0);
    }

    private void mostrarResultados(@Nullable List<ResultadoBusqueda> datos) {
        List<ResultadoBusqueda> filtrados = new ArrayList<>();
        if (datos != null) {
            for (ResultadoBusqueda r : datos) {
                if (!soloConStock || r.getPublicacion().getStock() > 0) {
                    filtrados.add(r);
                }
            }
        }
        adapter.submit(filtrados);
        boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        actualizarVacio(filtrados.isEmpty() && !cargando);
    }

    private void ejecutarBusqueda() {
        BigDecimal minimo;
        BigDecimal maximo;
        try {
            minimo = leerDecimalOpcional(campoMinimo);
            maximo = leerDecimalOpcional(campoMaximo);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), R.string.busqueda_error_precio_invalido,
                    Toast.LENGTH_LONG).show();
            return;
        }
        String texto = campoBuscar.getText() == null ? "" : campoBuscar.getText().toString().trim();
        viewModel.buscar(texto, idCategoriaSeleccionada, minimo, maximo, ordenSeleccionado);
    }

    private void actualizarVacio(boolean mostrar) {
        textoVacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private BigDecimal leerDecimalOpcional(EditText campo) {
        String valor = campo.getText() == null ? "" : campo.getText().toString().trim();
        if (valor.isEmpty()) {
            return null;
        }
        return new BigDecimal(valor);
    }

    @Override
    public void onDetalle(ResultadoBusqueda resultado) {
        Publicacion publicacion = resultado.getPublicacion();
        Producto producto = publicacion.getProducto();
        Negocio negocio = resultado.getNegocio();
        Bundle argumentos = new Bundle();
        argumentos.putString(DetalleBusquedaFragment.ARG_ID_PUBLICACION, publicacion.getId());
        argumentos.putString(DetalleBusquedaFragment.ARG_ID_PRODUCTO, producto.getId());
        argumentos.putString(DetalleBusquedaFragment.ARG_PRODUCTO, producto.getNombre());
        argumentos.putString(DetalleBusquedaFragment.ARG_CATEGORIA, producto.getNombreCategoria());
        argumentos.putString(DetalleBusquedaFragment.ARG_DESCRIPCION, producto.getDescripcion());
        argumentos.putString(DetalleBusquedaFragment.ARG_ESPECIFICACIONES,
                producto.getEspecificaciones());
        argumentos.putString(DetalleBusquedaFragment.ARG_PRECIO,
                resultado.getPrecio().toPlainString());
        argumentos.putInt(DetalleBusquedaFragment.ARG_STOCK, publicacion.getStock());
        argumentos.putBoolean(DetalleBusquedaFragment.ARG_MAS_BARATA, resultado.isMasBarata());
        argumentos.putString(DetalleBusquedaFragment.ARG_ID_NEGOCIO, negocio.getId());
        argumentos.putString(DetalleBusquedaFragment.ARG_NEGOCIO, negocio.getNombre());
        argumentos.putString(DetalleBusquedaFragment.ARG_DIRECCION, negocio.getDireccion());
        List<ImagenProducto> imagenes = publicacion.getImagenes();
        if (!imagenes.isEmpty()) {
            argumentos.putString(DetalleBusquedaFragment.ARG_IMAGEN_URL,
                    imagenes.get(0).urlPublica(BuildConfig.SUPABASE_URL));
        }
        Navigation.findNavController(requireView())
                .navigate(R.id.action_busqueda_to_detalle, argumentos);
    }

    @Override
    public void onComparar(ResultadoBusqueda resultado) {
        Producto producto = resultado.getPublicacion().getProducto();
        Bundle argumentos = new Bundle();
        argumentos.putString(ComparacionFragment.ARG_ID_PRODUCTO, producto.getId());
        argumentos.putString(ComparacionFragment.ARG_NOMBRE_PRODUCTO, producto.getNombre());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_busqueda_to_comparacion, argumentos);
    }

    @Override
    public void onVerMapa(ResultadoBusqueda resultado) {
        Producto producto = resultado.getPublicacion().getProducto();
        Intent intent = new Intent(requireContext(), MapaActivity.class);
        intent.putExtra(MapaActivity.EXTRA_ID_PRODUCTO, producto.getId());
        intent.putExtra(MapaActivity.EXTRA_NOMBRE_PRODUCTO, producto.getNombre());
        startActivity(intent);
    }

    @Override
    public void onAgregarDeseo(ResultadoBusqueda resultado) {
        listaDeseosViewModel.agregar(resultado.getPublicacion());
    }
}
