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
import com.google.android.material.textfield.TextInputEditText;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.ui.lista_deseos.ListaDeseosActivity;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pantalla principal de búsqueda por producto, filtros opcionales y ordenamiento (R18–R21). */
public final class BusquedaFragment extends Fragment
        implements ResultadoBusquedaAdapter.OnResultadoClickListener {
    private final List<Categoria> opcionesCategorias = new ArrayList<>();
    private BusquedaViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private ResultadoBusquedaAdapter adapter;
    private TextInputEditText campoBuscar;
    private AutoCompleteTextView selectorCategoria;
    private AutoCompleteTextView selectorOrden;
    private TextInputEditText campoMinimo;
    private TextInputEditText campoMaximo;
    private String idCategoriaSeleccionada;
    private String ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_ASC;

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
        selectorOrden = vista.findViewById(R.id.actvOrdenPrecio);
        campoMinimo = vista.findViewById(R.id.etPrecioMinimo);
        campoMaximo = vista.findViewById(R.id.etPrecioMaximo);
        ProgressBar progreso = vista.findViewById(R.id.pbBusqueda);
        TextView vacio = vista.findViewById(R.id.tvVacioBusqueda);
        MaterialButton cargarMas = vista.findViewById(R.id.btnCargarMasBusqueda);

        RecyclerView lista = vista.findViewById(R.id.rvResultadosBusqueda);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ResultadoBusquedaAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        configurarOrden();
        configurarAcciones(vista, cargarMas);

        viewModel.getCategorias().observe(getViewLifecycleOwner(),
                datos -> actualizarCategorias(datos));
        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            actualizarVacio(vacio, adapter.getItemCount() == 0 && !cargando);
        });
        viewModel.getResultados().observe(getViewLifecycleOwner(), datos -> {
            adapter.submit(datos);
            boolean sinDatos = datos == null || datos.isEmpty();
            boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
            actualizarVacio(vacio, sinDatos && !cargando);
        });
        viewModel.getHayMas().observe(getViewLifecycleOwner(),
                hay -> cargarMas.setVisibility(Boolean.TRUE.equals(hay) ? View.VISIBLE : View.GONE));
        viewModel.getCargandoMas().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            cargarMas.setEnabled(!activo);
            cargarMas.setText(activo ? R.string.busqueda_cargando_mas : R.string.busqueda_cargar_mas);
        });

        viewModel.cargarCategorias();
        viewModel.buscar("", null, null, null, ordenSeleccionado);
    }

    /** Configura botones de búsqueda, cuenta, lista de deseos y paginación. */
    private void configurarAcciones(View vista, MaterialButton cargarMas) {
        vista.findViewById(R.id.btnEjecutarBusqueda).setOnClickListener(v -> ejecutarBusqueda());
        vista.findViewById(R.id.btnIrListaDeseos).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ListaDeseosActivity.class)));
        vista.findViewById(R.id.btnCuentaBusqueda).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AuthActivity.class)));
        cargarMas.setOnClickListener(v -> viewModel.cargarMas());

        campoBuscar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                ejecutarBusqueda();
                return true;
            }
            return false;
        });
    }

    /** Configura el selector de ordenamiento por precio ascendente o descendente. */
    private void configurarOrden() {
        ArrayAdapter<CharSequence> adapterOrden = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.ordenes_precio,
                android.R.layout.simple_dropdown_item_1line);
        selectorOrden.setAdapter(adapterOrden);
        selectorOrden.setText(adapterOrden.getItem(0), false);
        selectorOrden.setOnItemClickListener((parent, view, position, id) -> {
            ordenSeleccionado = position == 1
                    ? FiltroBusqueda.ORDEN_PRECIO_DESC
                    : FiltroBusqueda.ORDEN_PRECIO_ASC;
            viewModel.cambiarOrden(ordenSeleccionado);
        });
    }

    /** Pobla el selector de categorías manteniendo la opción de ver todas. */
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
        if (idCategoriaSeleccionada == null) {
            selectorCategoria.setText(opcionesCategorias.get(0).getNombre(), false);
        }
        selectorCategoria.setOnItemClickListener((parent, view, position, id) -> {
            Categoria elegida = opcionesCategorias.get(position);
            idCategoriaSeleccionada = elegida.getId().isEmpty() ? null : elegida.getId();
            ejecutarBusqueda();
        });
    }

    /** Lee el formulario de búsqueda y solicita resultados al ViewModel. */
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

    /** Muestra u oculta el mensaje de sin resultados. */
    private void actualizarVacio(TextView vacio, boolean mostrar) {
        vacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    /** Convierte un campo numérico opcional a BigDecimal o null si está vacío. */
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
