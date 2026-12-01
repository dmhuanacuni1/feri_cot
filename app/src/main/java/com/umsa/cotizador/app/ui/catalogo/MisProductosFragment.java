package com.umsa.cotizador.app.ui.catalogo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;

import java.util.ArrayList;
import java.util.List;

/** Lista las publicaciones del negocio seleccionado y navega al formulario (R12–R17). */
public final class MisProductosFragment extends Fragment
        implements ProductoAdapter.OnProductoClickListener {
    /** Argumento obligatorio con el UUID del negocio propietario. */
    public static final String ARG_ID_NEGOCIO = "id_negocio";
    /** Argumento opcional con el nombre del negocio para el encabezado. */
    public static final String ARG_NOMBRE_NEGOCIO = "nombre_negocio";

    private ProductoViewModel viewModel;
    private ProductoAdapter adapter;
    private String idNegocio = "";
    private String nombreNegocio = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mis_productos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        viewModel = ((NegociosActivity) requireActivity()).getProductoViewModel();
        leerArgumentos();

        TextView subtitulo = vista.findViewById(R.id.tvSubtituloNegocioCatalogo);
        subtitulo.setText(nombreNegocio.isEmpty()
                ? getString(R.string.catalogo_titulo)
                : getString(R.string.catalogo_subtitulo_negocio, nombreNegocio));

        ProgressBar progreso = vista.findViewById(R.id.pbProductos);
        TextView vacio = vista.findViewById(R.id.tvSinProductos);
        RecyclerView lista = vista.findViewById(R.id.rvMisProductos);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ProductoAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        configurarBotonNuevo(vista);

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
            actualizarEstadoVacio(vacio, adapter.getItemCount() == 0 && !activo);
        });
        viewModel.getPublicaciones().observe(getViewLifecycleOwner(), datos -> {
            adapter.submit(datos);
            boolean sinDatos = datos == null || datos.isEmpty();
            boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
            actualizarEstadoVacio(vacio, sinDatos && !cargando);
        });
        viewModel.cargarPorNegocio(idNegocio);
    }

    /** Lee el negocio seleccionado desde los argumentos de navegación. */
    private void leerArgumentos() {
        Bundle argumentos = getArguments();
        if (argumentos == null) {
            return;
        }
        idNegocio = argumentos.getString(ARG_ID_NEGOCIO, "");
        nombreNegocio = argumentos.getString(ARG_NOMBRE_NEGOCIO, "");
    }

    /** Muestra u oculta el mensaje de catálogo vacío. */
    private void actualizarEstadoVacio(TextView vacio, boolean mostrar) {
        vacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    /** Habilita el botón flotante de creación solo para roles autorizados. */
    private void configurarBotonNuevo(View vista) {
        FloatingActionButton boton = vista.findViewById(R.id.fabNuevoProducto);
        boton.setVisibility(viewModel.puedeGestionar() ? View.VISIBLE : View.GONE);
        boton.setOnClickListener(v -> {
            viewModel.limpiarGuardado();
            Bundle argumentos = new Bundle();
            argumentos.putString(ProductoFormFragment.ARG_ID_NEGOCIO, idNegocio);
            argumentos.putString(ProductoFormFragment.ARG_NOMBRE_NEGOCIO, nombreNegocio);
            Navigation.findNavController(vista)
                    .navigate(R.id.action_mis_productos_to_form, argumentos);
        });
    }

    @Override
    public void onEditar(Publicacion publicacion) {
        viewModel.limpiarGuardado();
        Producto producto = publicacion.getProducto();
        Bundle argumentos = new Bundle();
        argumentos.putString(ProductoFormFragment.ARG_ID_NEGOCIO, idNegocio);
        argumentos.putString(ProductoFormFragment.ARG_NOMBRE_NEGOCIO, nombreNegocio);
        argumentos.putString(ProductoFormFragment.ARG_ID_PUBLICACION, publicacion.getId());
        argumentos.putString(ProductoFormFragment.ARG_ID_PRODUCTO, producto.getId());
        argumentos.putString(ProductoFormFragment.ARG_ID_CATEGORIA, producto.getIdCategoria());
        argumentos.putString(ProductoFormFragment.ARG_NOMBRE_CATEGORIA,
                producto.getNombreCategoria());
        argumentos.putString(ProductoFormFragment.ARG_NOMBRE, producto.getNombre());
        argumentos.putString(ProductoFormFragment.ARG_DESCRIPCION, producto.getDescripcion());
        argumentos.putString(ProductoFormFragment.ARG_ESPECIFICACIONES,
                producto.getEspecificaciones());
        argumentos.putString(ProductoFormFragment.ARG_PRECIO,
                publicacion.getPrecio().toPlainString());
        argumentos.putInt(ProductoFormFragment.ARG_STOCK, publicacion.getStock());
        argumentos.putString(ProductoFormFragment.ARG_ESTADO, publicacion.getEstado());
        List<ImagenProducto> imagenes = publicacion.getImagenes();
        if (!imagenes.isEmpty()) {
            argumentos.putString(ProductoFormFragment.ARG_IMAGEN_URL,
                    imagenes.get(0).urlPublica(BuildConfig.SUPABASE_URL));
        }
        Navigation.findNavController(requireView())
                .navigate(R.id.action_mis_productos_to_form, argumentos);
    }

    @Override
    public void onEliminar(Publicacion publicacion) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.catalogo_confirmar_eliminar_titulo)
                .setMessage(getString(R.string.catalogo_confirmar_eliminar_mensaje,
                        publicacion.getProducto().getNombre()))
                .setNegativeButton(R.string.catalogo_cancelar, null)
                .setPositiveButton(R.string.catalogo_eliminar,
                        (dialog, which) -> viewModel.eliminar(idNegocio, publicacion.getId()))
                .show();
    }
}
