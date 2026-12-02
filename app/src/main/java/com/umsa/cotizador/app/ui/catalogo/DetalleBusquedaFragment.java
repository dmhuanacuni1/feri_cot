package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;
import com.umsa.cotizador.app.ui.resenas.ResenasActivity;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.ComparacionViewModel;
import com.umsa.cotizador.app.viewmodel.ResenasViewModel;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Detalle completo de un producto con fotografía, comparativa de vendedores,
 * bloque de calificación/comentario y botón de Lista de Deseos (R18–R25, Mod 11).
 */
public final class DetalleBusquedaFragment extends Fragment {
    /** Argumento con el UUID de la publicación. */
    public static final String ARG_ID_PUBLICACION = "id_publicacion";
    /** Argumento con el UUID del producto. */
    public static final String ARG_ID_PRODUCTO = "id_producto";
    /** Argumento con el nombre del producto. */
    public static final String ARG_PRODUCTO = "producto";
    /** Argumento con el nombre de la categoría. */
    public static final String ARG_CATEGORIA = "categoria";
    /** Argumento con la descripción del producto. */
    public static final String ARG_DESCRIPCION = "descripcion";
    /** Argumento con las especificaciones técnicas. */
    public static final String ARG_ESPECIFICACIONES = "especificaciones";
    /** Argumento con el precio en texto. */
    public static final String ARG_PRECIO = "precio";
    /** Argumento con el stock disponible. */
    public static final String ARG_STOCK = "stock";
    /** Argumento que indica si es la opción más barata. */
    public static final String ARG_MAS_BARATA = "mas_barata";
    /** Argumento con el UUID del negocio. */
    public static final String ARG_ID_NEGOCIO = "id_negocio";
    /** Argumento con el nombre del negocio. */
    public static final String ARG_NEGOCIO = "negocio";
    /** Argumento con la dirección o referencia escrita del puesto. */
    public static final String ARG_DIRECCION = "direccion";
    /** Argumento con la URL pública de la foto principal. */
    public static final String ARG_IMAGEN_URL = "imagen_url";

    private ComparacionViewModel comparacionViewModel;
    private ResenasViewModel resenasViewModel;
    private LinearLayout contenedorVendedores;
    private TextView tvCalificaEstado;
    private RatingBar rbEstrellas;
    private EditText etComentario;
    private MaterialButton btnCalificarAccion;

    private String idProducto = "";
    private String idPublicacion = "";
    private String idNegocio = "";
    private String nombreProducto = "";
    private String nombreNegocio = "";
    private String direccionNegocio = "";
    private BigDecimal precio = BigDecimal.ZERO;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_detalle_busqueda, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        Bundle args = getArguments();
        if (args == null) {
            return;
        }
        BusquedaActivity actividad = (BusquedaActivity) requireActivity();
        comparacionViewModel = actividad.getComparacionViewModel();
        resenasViewModel = actividad.getResenasViewModel();

        leerArgumentos(args);
        poblarCabeceraYFoto(vista, args);

        contenedorVendedores = vista.findViewById(R.id.contenedorDetalleVendedores);
        tvCalificaEstado = vista.findViewById(R.id.tvDetalleCalificaEstado);
        rbEstrellas = vista.findViewById(R.id.rbDetalleEstrellas);
        etComentario = vista.findViewById(R.id.etDetalleComentario);
        btnCalificarAccion = vista.findViewById(R.id.btnDetalleCalificarAccion);

        vista.findViewById(R.id.tvDetalleVerMapaLink).setOnClickListener(v -> abrirMapa());
        vista.findViewById(R.id.btnDetalleResenas).setOnClickListener(v -> abrirResenasCompletas());
        vista.findViewById(R.id.btnDetalleDeseo).setOnClickListener(v ->
                agregarAListaDeseos(actividad, args));
        btnCalificarAccion.setOnClickListener(v -> manejarAccionCalificacion());

        comparacionViewModel.getResumen().observe(getViewLifecycleOwner(),
                resumen -> mostrarVendedores(resumen));
        resenasViewModel.getResumenCalificaciones().observe(getViewLifecycleOwner(),
                res -> actualizarCalificacion(res));

        if (!idProducto.isEmpty()) {
            comparacionViewModel.comparar(idProducto, nombreProducto);
            resenasViewModel.cargar(idProducto);
        }
        actualizarEstadoSesionCalificacion();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (resenasViewModel != null) {
            actualizarEstadoSesionCalificacion();
            if (!idProducto.isEmpty()) {
                resenasViewModel.cargar(idProducto);
            }
        }
    }

    private void leerArgumentos(Bundle args) {
        idPublicacion = args.getString(ARG_ID_PUBLICACION, "");
        idProducto = args.getString(ARG_ID_PRODUCTO, "");
        idNegocio = args.getString(ARG_ID_NEGOCIO, "");
        nombreProducto = args.getString(ARG_PRODUCTO, "");
        nombreNegocio = args.getString(ARG_NEGOCIO, "");
        direccionNegocio = args.getString(ARG_DIRECCION, "");
        precio = decimal(args.getString(ARG_PRECIO, "0"));
    }

    private void poblarCabeceraYFoto(View vista, Bundle args) {
        ((TextView) vista.findViewById(R.id.tvDetalleProducto)).setText(nombreProducto);
        String cat = args.getString(ARG_CATEGORIA, "");
        String desc = args.getString(ARG_DESCRIPCION, "");
        String subtitulo = cat.isEmpty() ? getString(R.string.catalogo_sin_categoria) : cat;
        if (!desc.isEmpty()) {
            subtitulo = subtitulo + " · " + desc;
        }
        ((TextView) vista.findViewById(R.id.tvDetalleCategoria)).setText(subtitulo);
        ((TextView) vista.findViewById(R.id.tvDetalleStock)).setText(
                getString(R.string.busqueda_stock_disponible, args.getInt(ARG_STOCK, 0)));

        ImageView foto = vista.findViewById(R.id.ivDetalleFoto);
        TextView sinFoto = vista.findViewById(R.id.tvDetalleSinFoto);
        String urlFoto = args.getString(ARG_IMAGEN_URL, "");
        if (!urlFoto.isEmpty()) {
            foto.setVisibility(View.VISIBLE);
            sinFoto.setVisibility(View.GONE);
            Glide.with(this).load(urlFoto).into(foto);
        }
    }

    private void mostrarVendedores(@Nullable ResumenComparacion resumen) {
        contenedorVendedores.removeAllViews();
        List<ResultadoBusqueda> ofertas = resumen == null
                ? Collections.emptyList() : resumen.getOfertas();
        if (ofertas.isEmpty()) {
            agregarFilaVendedor(nombreNegocio, direccionNegocio, precio);
            return;
        }
        int limite = Math.min(ofertas.size(), 4);
        for (int i = 0; i < limite; i++) {
            ResultadoBusqueda o = ofertas.get(i);
            agregarFilaVendedor(o.getNombreNegocio(),
                    o.getNegocio().getDireccion(), o.getPrecio());
        }
    }

    private void agregarFilaVendedor(String nombre, @Nullable String dir, BigDecimal valor) {
        LinearLayout fila = new LinearLayout(requireContext());
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(0, 8, 0, 8);

        LinearLayout columna = new LinearLayout(requireContext());
        columna.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        columna.setLayoutParams(colParams);

        TextView tvNombre = new TextView(requireContext());
        String etiqueta = (dir == null || dir.isEmpty()) ? nombre : nombre + " · " + dir;
        tvNombre.setText(etiqueta);
        tvNombre.setTextColor(ContextCompat.getColor(requireContext(), R.color.uyustus_dark));
        tvNombre.setTextSize(13f);
        tvNombre.setTypeface(null, Typeface.BOLD);
        columna.addView(tvNombre);

        TextView tvPrecio = new TextView(requireContext());
        tvPrecio.setText(Formato.dinero(valor.doubleValue()));
        tvPrecio.setTextColor(ContextCompat.getColor(requireContext(), R.color.uyustus_primary));
        tvPrecio.setTextSize(14f);
        tvPrecio.setTypeface(null, Typeface.BOLD);

        fila.addView(columna);
        fila.addView(tvPrecio);
        contenedorVendedores.addView(fila);
    }

    private void actualizarEstadoSesionCalificacion() {
        boolean autenticado = resenasViewModel.estaAutenticado();
        etComentario.setEnabled(autenticado);
        rbEstrellas.setIsIndicator(!autenticado);
        if (autenticado) {
            tvCalificaEstado.setText(R.string.detalle_califica_activo);
            btnCalificarAccion.setText(R.string.perfil_guardar);
        } else {
            tvCalificaEstado.setText(R.string.detalle_califica_login);
            btnCalificarAccion.setText(R.string.busqueda_iniciar_sesion);
        }
    }

    private void actualizarCalificacion(@Nullable ResumenCalificaciones resumen) {
        if (resumen == null) {
            return;
        }
        if (resenasViewModel.estaAutenticado() && resumen.getMiPuntaje() > 0) {
            rbEstrellas.setRating(resumen.getMiPuntaje());
        } else if (resumen.getTotalVotos() > 0) {
            rbEstrellas.setRating((float) resumen.getPromedio());
        }
    }

    private void manejarAccionCalificacion() {
        if (!resenasViewModel.estaAutenticado()) {
            Intent intent = new Intent(requireContext(), AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_RETORNO, true);
            startActivity(intent);
            return;
        }
        int estrellas = Math.round(rbEstrellas.getRating());
        if (estrellas < 1 || estrellas > 5) {
            Toast.makeText(requireContext(), R.string.resenas_error_estrellas,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String texto = etComentario.getText() == null
                ? "" : etComentario.getText().toString().trim();
        resenasViewModel.guardarValoracionYComentario(
                idProducto, idPublicacion, estrellas, texto, Comentario.TIPO_PRECIO);
        if (!texto.isEmpty()) {
            etComentario.setText("");
        }
    }

    private void abrirMapa() {
        Intent intent = new Intent(requireContext(), MapaActivity.class);
        intent.putExtra(MapaActivity.EXTRA_ID_PRODUCTO, idProducto);
        intent.putExtra(MapaActivity.EXTRA_NOMBRE_PRODUCTO, nombreProducto);
        startActivity(intent);
    }

    private void abrirResenasCompletas() {
        Intent intent = new Intent(requireContext(), ResenasActivity.class);
        intent.putExtra(ResenasActivity.EXTRA_ID_PRODUCTO, idProducto);
        intent.putExtra(ResenasActivity.EXTRA_ID_PUBLICACION, idPublicacion);
        intent.putExtra(ResenasActivity.EXTRA_ID_NEGOCIO, idNegocio);
        intent.putExtra(ResenasActivity.EXTRA_NOMBRE_PRODUCTO, nombreProducto);
        intent.putExtra(ResenasActivity.EXTRA_NOMBRE_NEGOCIO, nombreNegocio);
        startActivity(intent);
    }

    private void agregarAListaDeseos(BusquedaActivity actividad, Bundle args) {
        String cat = args.getString(ARG_CATEGORIA, "");
        String desc = args.getString(ARG_DESCRIPCION, "");
        String especs = args.getString(ARG_ESPECIFICACIONES, "");
        Producto producto = new Producto(idProducto, "", cat, nombreProducto,
                desc, especs, Producto.ESTADO_ACTIVO, null);
        Publicacion publicacion = new Publicacion(idPublicacion, idNegocio, nombreNegocio,
                producto, precio, args.getInt(ARG_STOCK, 0),
                Publicacion.ESTADO_ACTIVA, false, null, Collections.emptyList());
        actividad.getListaDeseosViewModel().agregar(publicacion);
    }

    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
