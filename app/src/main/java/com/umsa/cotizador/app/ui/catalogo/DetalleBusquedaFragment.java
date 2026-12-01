package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;
import com.umsa.cotizador.app.ui.resenas.ResenasActivity;
import com.umsa.cotizador.app.util.Formato;

import java.math.BigDecimal;
import java.util.Collections;

/** Detalle completo de una publicación seleccionada desde la búsqueda (R18–R21). */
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

        ImageView foto = vista.findViewById(R.id.ivDetalleFoto);
        String urlFoto = args.getString(ARG_IMAGEN_URL, "");
        if (!urlFoto.isEmpty()) {
            foto.setVisibility(View.VISIBLE);
            Glide.with(this).load(urlFoto).into(foto);
        }

        BigDecimal precio = decimal(args.getString(ARG_PRECIO, "0"));
        ((TextView) vista.findViewById(R.id.tvDetallePrecio))
                .setText(Formato.dinero(precio.doubleValue()));
        vista.findViewById(R.id.tvDetalleMasBarato).setVisibility(
                args.getBoolean(ARG_MAS_BARATA, false) ? View.VISIBLE : View.GONE);

        ((TextView) vista.findViewById(R.id.tvDetalleProducto))
                .setText(args.getString(ARG_PRODUCTO, ""));
        String cat = args.getString(ARG_CATEGORIA, "");
        ((TextView) vista.findViewById(R.id.tvDetalleCategoria)).setText(
                cat.isEmpty() ? getString(R.string.catalogo_sin_categoria) : cat);

        ((TextView) vista.findViewById(R.id.tvDetalleDescripcion))
                .setText(args.getString(ARG_DESCRIPCION, ""));
        String especs = args.getString(ARG_ESPECIFICACIONES, "");
        ((TextView) vista.findViewById(R.id.tvDetalleEspecificaciones)).setText(
                especs.isEmpty() ? getString(R.string.busqueda_sin_especificaciones) : especs);
        ((TextView) vista.findViewById(R.id.tvDetalleStock)).setText(
                getString(R.string.busqueda_stock_disponible, args.getInt(ARG_STOCK, 0)));
        ((TextView) vista.findViewById(R.id.tvDetalleNegocio))
                .setText(args.getString(ARG_NEGOCIO, ""));
        ((TextView) vista.findViewById(R.id.tvDetalleDireccion))
                .setText(args.getString(ARG_DIRECCION, ""));

        String idPublicacion = args.getString(ARG_ID_PUBLICACION, "");
        String idProducto = args.getString(ARG_ID_PRODUCTO, "");
        String idNegocio = args.getString(ARG_ID_NEGOCIO, "");
        String nombreProducto = args.getString(ARG_PRODUCTO, "");
        String nombreNegocio = args.getString(ARG_NEGOCIO, "");
        vista.findViewById(R.id.btnDetalleComparar).setOnClickListener(v -> {
            Bundle comparacionArgs = new Bundle();
            comparacionArgs.putString(ComparacionFragment.ARG_ID_PRODUCTO, idProducto);
            comparacionArgs.putString(ComparacionFragment.ARG_NOMBRE_PRODUCTO, nombreProducto);
            Navigation.findNavController(vista)
                    .navigate(R.id.action_detalle_to_comparacion, comparacionArgs);
        });
        vista.findViewById(R.id.btnDetalleMapa).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), MapaActivity.class);
            intent.putExtra(MapaActivity.EXTRA_ID_PRODUCTO, idProducto);
            intent.putExtra(MapaActivity.EXTRA_NOMBRE_PRODUCTO, nombreProducto);
            startActivity(intent);
        });
        vista.findViewById(R.id.btnDetalleDeseo).setOnClickListener(v -> {
            Producto producto = new Producto(idProducto, "", cat, nombreProducto,
                    args.getString(ARG_DESCRIPCION, ""), especs, Producto.ESTADO_ACTIVO, null);
            Publicacion publicacion = new Publicacion(idPublicacion, "", nombreNegocio, producto,
                    precio, args.getInt(ARG_STOCK, 0), Publicacion.ESTADO_ACTIVA, false, null,
                    Collections.emptyList());
            ((BusquedaActivity) requireActivity()).getListaDeseosViewModel().agregar(publicacion);
        });
        vista.findViewById(R.id.btnDetalleResenas).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ResenasActivity.class);
            intent.putExtra(ResenasActivity.EXTRA_ID_PRODUCTO, idProducto);
            intent.putExtra(ResenasActivity.EXTRA_ID_PUBLICACION, idPublicacion);
            intent.putExtra(ResenasActivity.EXTRA_ID_NEGOCIO, idNegocio);
            intent.putExtra(ResenasActivity.EXTRA_NOMBRE_PRODUCTO, nombreProducto);
            intent.putExtra(ResenasActivity.EXTRA_NOMBRE_NEGOCIO, nombreNegocio);
            startActivity(intent);
        });
    }

    /** Convierte el precio recibido por argumento a BigDecimal de forma segura. */
    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
