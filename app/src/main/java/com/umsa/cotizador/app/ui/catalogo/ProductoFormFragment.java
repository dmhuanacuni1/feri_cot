package com.umsa.cotizador.app.ui.catalogo;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.ImagenSubida;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.utils.ImagenUtils;
import com.umsa.cotizador.app.viewmodel.ProductoViewModel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Formulario de alta y edición de productos, publicaciones y fotos (R12–R17). */
public final class ProductoFormFragment extends Fragment {
    /** Argumento con el UUID del negocio propietario. */
    public static final String ARG_ID_NEGOCIO = "id_negocio";
    /** Argumento con el nombre del negocio para el encabezado. */
    public static final String ARG_NOMBRE_NEGOCIO = "nombre_negocio";
    /** Argumento con el UUID de la publicación en edición. */
    public static final String ARG_ID_PUBLICACION = "id_publicacion";
    /** Argumento con el UUID del producto en edición. */
    public static final String ARG_ID_PRODUCTO = "id_producto";
    /** Argumento con el UUID de categoría actual. */
    public static final String ARG_ID_CATEGORIA = "id_categoria";
    /** Argumento con el nombre de categoría actual. */
    public static final String ARG_NOMBRE_CATEGORIA = "nombre_categoria";
    /** Argumento con el nombre del producto. */
    public static final String ARG_NOMBRE = "nombre";
    /** Argumento con la descripción del producto. */
    public static final String ARG_DESCRIPCION = "descripcion";
    /** Argumento con las especificaciones del producto. */
    public static final String ARG_ESPECIFICACIONES = "especificaciones";
    /** Argumento con el precio en texto. */
    public static final String ARG_PRECIO = "precio";
    /** Argumento con el stock disponible. */
    public static final String ARG_STOCK = "stock";
    /** Argumento con el estado de la publicación. */
    public static final String ARG_ESTADO = "estado";
    /** Argumento con la URL pública de la foto de portada actual. */
    public static final String ARG_IMAGEN_URL = "imagen_url";

    private final List<Uri> fotosSeleccionadas = new ArrayList<>();
    private final Handler principal = new Handler(Looper.getMainLooper());
    private ExecutorService compresor;

    private ProductoViewModel viewModel;
    private TextInputEditText campoNombre;
    private AutoCompleteTextView campoCategoria;
    private TextInputEditText campoDescripcion;
    private TextInputEditText campoEspecificaciones;
    private TextInputEditText campoPrecio;
    private TextInputEditText campoStock;
    private AutoCompleteTextView campoEstado;
    private ImageView previewFoto;
    private TextView resumenFotos;
    private MaterialButton botonGuardar;

    private String idNegocio = "";
    private String nombreNegocio = "";
    private String idPublicacion = "";
    private String idProducto = "";
    private String idCategoria = "";

    private final ActivityResultLauncher<String> selectorFotos =
            registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
                fotosSeleccionadas.clear();
                if (uris != null) {
                    fotosSeleccionadas.addAll(uris);
                }
                actualizarResumenFotos();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_producto_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        compresor = Executors.newSingleThreadExecutor();
        viewModel = ((NegociosActivity) requireActivity()).getProductoViewModel();

        TextView textoNegocio = vista.findViewById(R.id.tvNegocioProductoForm);
        campoNombre = vista.findViewById(R.id.etNombreProducto);
        campoCategoria = vista.findViewById(R.id.actvCategoriaProducto);
        campoDescripcion = vista.findViewById(R.id.etDescripcionProducto);
        campoEspecificaciones = vista.findViewById(R.id.etEspecificacionesProducto);
        campoPrecio = vista.findViewById(R.id.etPrecioProducto);
        campoStock = vista.findViewById(R.id.etStockProducto);
        campoEstado = vista.findViewById(R.id.actvEstadoPublicacion);
        previewFoto = vista.findViewById(R.id.ivPreviewProducto);
        resumenFotos = vista.findViewById(R.id.tvResumenFotos);
        MaterialButton botonFotos = vista.findViewById(R.id.btnSeleccionarFotos);
        botonGuardar = vista.findViewById(R.id.btnGuardarProducto);

        configurarEstados();
        restaurarArgumentos();
        textoNegocio.setText(nombreNegocio);

        botonFotos.setOnClickListener(v -> selectorFotos.launch("image/*"));
        botonGuardar.setOnClickListener(v -> enviarFormulario());

        viewModel.getCategorias().observe(getViewLifecycleOwner(),
                categorias -> poblarCategorias(categorias));
        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando ->
                botonGuardar.setEnabled(!Boolean.TRUE.equals(cargando)));
        viewModel.getGuardado().observe(getViewLifecycleOwner(), guardada -> {
            if (guardada != null) {
                viewModel.limpiarGuardado();
                Navigation.findNavController(vista).popBackStack();
            }
        });
        viewModel.cargarCategorias();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (compresor != null) {
            compresor.shutdownNow();
            compresor = null;
        }
    }

    /** Configura el selector de estado con los valores Activa, Suspendida y Agotada. */
    private void configurarEstados() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.estados_publicacion,
                android.R.layout.simple_dropdown_item_1line);
        campoEstado.setAdapter(adapter);
        campoEstado.setText(Publicacion.ESTADO_ACTIVA, false);
    }

    /** Carga en el formulario los valores recibidos cuando se edita una publicación. */
    private void restaurarArgumentos() {
        Bundle argumentos = getArguments();
        if (argumentos == null) {
            campoStock.setText("1");
            return;
        }
        idNegocio = argumentos.getString(ARG_ID_NEGOCIO, "");
        nombreNegocio = argumentos.getString(ARG_NOMBRE_NEGOCIO, "");
        idPublicacion = argumentos.getString(ARG_ID_PUBLICACION, "");
        idProducto = argumentos.getString(ARG_ID_PRODUCTO, "");
        idCategoria = argumentos.getString(ARG_ID_CATEGORIA, "");
        campoNombre.setText(argumentos.getString(ARG_NOMBRE, ""));
        campoCategoria.setText(argumentos.getString(ARG_NOMBRE_CATEGORIA, ""), false);
        campoDescripcion.setText(argumentos.getString(ARG_DESCRIPCION, ""));
        String especs = argumentos.getString(ARG_ESPECIFICACIONES, "");
        campoEspecificaciones.setText(especs.replace(" · ", "\n"));
        campoPrecio.setText(argumentos.getString(ARG_PRECIO, ""));
        if (argumentos.containsKey(ARG_STOCK)) {
            campoStock.setText(String.valueOf(argumentos.getInt(ARG_STOCK, 1)));
        } else {
            campoStock.setText("1");
        }
        String estado = argumentos.getString(ARG_ESTADO, Publicacion.ESTADO_ACTIVA);
        if (Publicacion.estadoValido(estado)) {
            campoEstado.setText(estado, false);
        }
        String imagenUrl = argumentos.getString(ARG_IMAGEN_URL, "");
        if (!imagenUrl.isEmpty()) {
            previewFoto.setVisibility(View.VISIBLE);
            Glide.with(this).load(imagenUrl).into(previewFoto);
        }
    }

    /** Actualiza las sugerencias desplegables de categorías existentes. */
    private void poblarCategorias(List<Categoria> categorias) {
        if (categorias == null) {
            return;
        }
        ArrayAdapter<Categoria> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                categorias);
        campoCategoria.setAdapter(adapter);
    }

    /** Actualiza el texto y vista previa según las fotos seleccionadas. */
    private void actualizarResumenFotos() {
        if (fotosSeleccionadas.isEmpty()) {
            resumenFotos.setText(R.string.catalogo_fotos_ninguna);
            return;
        }
        resumenFotos.setText(getString(R.string.catalogo_fotos_seleccionadas,
                fotosSeleccionadas.size()));
        previewFoto.setVisibility(View.VISIBLE);
        Glide.with(this).load(fotosSeleccionadas.get(0)).into(previewFoto);
    }

    /** Lee los campos del formulario, comprime fotos fuera del hilo UI y guarda. */
    private void enviarFormulario() {
        BigDecimal precio;
        int stock;
        try {
            precio = new BigDecimal(texto(campoPrecio));
            stock = Integer.parseInt(texto(campoStock));
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), R.string.catalogo_error_precio_stock,
                    Toast.LENGTH_LONG).show();
            return;
        }

        String categoriaTexto = texto(campoCategoria);
        String estadoSeleccionado = texto(campoEstado);
        if (!Publicacion.estadoValido(estadoSeleccionado)) {
            estadoSeleccionado = Publicacion.ESTADO_ACTIVA;
        }

        Producto producto = new Producto(
                idProducto,
                idCategoria,
                categoriaTexto,
                texto(campoNombre),
                texto(campoDescripcion),
                texto(campoEspecificaciones),
                Producto.ESTADO_ACTIVO,
                null);
        Publicacion publicacion = new Publicacion(
                idPublicacion,
                idNegocio,
                nombreNegocio,
                producto,
                precio,
                stock,
                estadoSeleccionado,
                false,
                null,
                Collections.emptyList());

        if (fotosSeleccionadas.isEmpty()) {
            viewModel.guardar(idNegocio, categoriaTexto, publicacion, Collections.emptyList());
            return;
        }

        botonGuardar.setEnabled(false);
        resumenFotos.setText(R.string.catalogo_procesando_fotos);
        final ContentResolver resolver = requireContext().getApplicationContext().getContentResolver();
        final List<Uri> copiaUris = new ArrayList<>(fotosSeleccionadas);
        compresor.execute(() -> {
            List<ImagenSubida> listas = comprimirTodas(resolver, copiaUris);
            principal.post(() -> {
                if (!isAdded()) {
                    return;
                }
                botonGuardar.setEnabled(true);
                actualizarResumenFotos();
                viewModel.guardar(idNegocio, categoriaTexto, publicacion, listas);
            });
        });
    }

    /** Comprime cada Uri seleccionada a JPEG para respetar el límite de Storage. */
    private List<ImagenSubida> comprimirTodas(ContentResolver resolver, List<Uri> uris) {
        List<ImagenSubida> resultado = new ArrayList<>();
        for (Uri uri : uris) {
            byte[] bytes = ImagenUtils.comprimirJpeg(resolver, uri);
            if (bytes != null && bytes.length > 0) {
                resultado.add(new ImagenSubida(bytes, "image/jpeg"));
            }
        }
        return resultado;
    }

    /** Obtiene texto recortado de un campo evitando valores nulos. */
    private String texto(EditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }
}
