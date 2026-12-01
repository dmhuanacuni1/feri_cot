package com.umsa.cotizador.app.ui.catalogo;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.utils.CatalogoVendedorPdfGenerator;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Lista las publicaciones del negocio seleccionado con estética del mockup Vendedor (R12–R17). */
public final class MisProductosFragment extends Fragment
        implements ProductoAdapter.OnProductoClickListener {
    /** Argumento obligatorio con el UUID del negocio propietario. */
    public static final String ARG_ID_NEGOCIO = "id_negocio";
    /** Argumento opcional con el nombre del negocio para el encabezado. */
    public static final String ARG_NOMBRE_NEGOCIO = "nombre_negocio";

    private final Handler principal = new Handler(Looper.getMainLooper());
    private ExecutorService pdfExecutor;
    private ProductoViewModel viewModel;
    private ProductoAdapter adapter;
    private TextView subtitulo;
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
        pdfExecutor = Executors.newSingleThreadExecutor();
        viewModel = ((NegociosActivity) requireActivity()).getProductoViewModel();
        leerArgumentos();

        TextView titulo = vista.findViewById(R.id.tvTituloNegocioCatalogo);
        titulo.setText(nombreNegocio.isEmpty()
                ? getString(R.string.catalogo_titulo) : nombreNegocio);
        subtitulo = vista.findViewById(R.id.tvSubtituloNegocioCatalogo);
        subtitulo.setText(getString(R.string.vendedor_resumen_count, 0));

        ProgressBar progreso = vista.findViewById(R.id.pbProductos);
        TextView vacio = vista.findViewById(R.id.tvSinProductos);
        RecyclerView lista = vista.findViewById(R.id.rvMisProductos);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ProductoAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        configurarBotones(vista);

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
            actualizarEstadoVacio(vacio, adapter.getItemCount() == 0 && !activo);
        });
        viewModel.getPublicaciones().observe(getViewLifecycleOwner(), datos -> {
            adapter.submit(datos);
            int total = datos == null ? 0 : datos.size();
            subtitulo.setText(getString(R.string.vendedor_resumen_count, total));
            boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
            actualizarEstadoVacio(vacio, total == 0 && !cargando);
        });
        viewModel.cargarPorNegocio(idNegocio);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (pdfExecutor != null) {
            pdfExecutor.shutdownNow();
            pdfExecutor = null;
        }
    }

    private void leerArgumentos() {
        Bundle argumentos = getArguments();
        if (argumentos == null) {
            return;
        }
        idNegocio = argumentos.getString(ARG_ID_NEGOCIO, "");
        nombreNegocio = argumentos.getString(ARG_NOMBRE_NEGOCIO, "");
    }

    private void actualizarEstadoVacio(TextView vacio, boolean mostrar) {
        vacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    private void configurarBotones(View vista) {
        MaterialButton botonNuevo = vista.findViewById(R.id.btnNuevoProductoVendedor);
        botonNuevo.setVisibility(viewModel.puedeGestionar() ? View.VISIBLE : View.GONE);
        botonNuevo.setOnClickListener(v -> {
            viewModel.limpiarGuardado();
            Bundle argumentos = new Bundle();
            argumentos.putString(ProductoFormFragment.ARG_ID_NEGOCIO, idNegocio);
            argumentos.putString(ProductoFormFragment.ARG_NOMBRE_NEGOCIO, nombreNegocio);
            Navigation.findNavController(vista)
                    .navigate(R.id.action_mis_productos_to_form, argumentos);
        });
        vista.findViewById(R.id.btnReportePdfVendedor).setOnClickListener(v -> exportarPdf());
        vista.findViewById(R.id.cardMiNegocioResumen).setOnClickListener(v ->
                Navigation.findNavController(vista).popBackStack());
    }

    private void exportarPdf() {
        List<Publicacion> lista = viewModel.getPublicaciones().getValue();
        List<Publicacion> snapshot = lista == null ? Collections.emptyList() : lista;
        Context appContext = requireContext().getApplicationContext();
        pdfExecutor.execute(() -> {
            try {
                File archivo = CatalogoVendedorPdfGenerator.exportar(
                        appContext, nombreNegocio, snapshot);
                principal.post(() -> {
                    if (isAdded()) {
                        abrirPdf(archivo);
                    }
                });
            } catch (IOException e) {
                principal.post(() -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                getString(R.string.vendedor_reporte_error, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void abrirPdf(File archivo) {
        Uri uri = FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".fileprovider", archivo);
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(),
                    getString(R.string.vendedor_reporte_guardado, archivo.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();
        }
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
    public void onFotos(Publicacion publicacion) {
        onEditar(publicacion);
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
