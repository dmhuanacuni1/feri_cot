package com.umsa.cotizador.app.ui.catalogo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;

import java.util.ArrayList;
import java.util.List;

/** Adapter del catálogo de publicaciones de un negocio del vendedor. */
public final class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {
    /** Callback de acciones sobre cada publicación del catálogo. */
    public interface OnProductoClickListener {
        /** Abre el formulario precargado para editar el producto y su publicación. */
        void onEditar(Publicacion publicacion);

        /** Solicita confirmar la eliminación de la publicación. */
        void onEliminar(Publicacion publicacion);
    }

    private final List<Publicacion> publicaciones;
    private final OnProductoClickListener listener;

    /** Crea el adapter con su lista inicial y su listener de acciones. */
    public ProductoAdapter(List<Publicacion> publicaciones, OnProductoClickListener listener) {
        this.publicaciones = publicaciones == null ? new ArrayList<>() : publicaciones;
        this.listener = listener;
    }

    /** Reemplaza las publicaciones mostradas y refresca el RecyclerView. */
    public void submit(List<Publicacion> datos) {
        publicaciones.clear();
        if (datos != null) {
            publicaciones.addAll(datos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_producto, padre, false);
        return new ProductoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder titular, int posicion) {
        titular.bind(publicaciones.get(posicion), listener);
    }

    @Override
    public int getItemCount() {
        return publicaciones.size();
    }

    /** ViewHolder de una tarjeta de publicación del catálogo. */
    static final class ProductoViewHolder extends RecyclerView.ViewHolder {
        private final ImageView foto;
        private final TextView nombre;
        private final TextView categoria;
        private final TextView precio;
        private final TextView especificaciones;
        private final TextView estadoStock;
        private final TextView verificado;
        private final MaterialButton editar;
        private final MaterialButton eliminar;

        ProductoViewHolder(View vista) {
            super(vista);
            foto = vista.findViewById(R.id.ivFotoProducto);
            nombre = vista.findViewById(R.id.tvNombreProducto);
            categoria = vista.findViewById(R.id.tvCategoriaProducto);
            precio = vista.findViewById(R.id.tvPrecioProducto);
            especificaciones = vista.findViewById(R.id.tvEspecificacionesProducto);
            estadoStock = vista.findViewById(R.id.tvEstadoStockProducto);
            verificado = vista.findViewById(R.id.tvVerificadoProducto);
            editar = vista.findViewById(R.id.btnEditarProducto);
            eliminar = vista.findViewById(R.id.btnEliminarProducto);
        }

        void bind(Publicacion publicacion, OnProductoClickListener listener) {
            Producto producto = publicacion.getProducto();
            nombre.setText(producto.getNombre());
            String nomCat = producto.getNombreCategoria();
            categoria.setText(nomCat == null || nomCat.isEmpty()
                    ? itemView.getContext().getString(R.string.catalogo_sin_categoria)
                    : nomCat);
            precio.setText(Formato.dinero(publicacion.getPrecio().doubleValue()));

            String especs = producto.getEspecificaciones();
            if (especs.isEmpty()) {
                especificaciones.setVisibility(View.GONE);
            } else {
                especificaciones.setVisibility(View.VISIBLE);
                especificaciones.setText(especs);
            }

            estadoStock.setText(itemView.getContext().getString(
                    R.string.catalogo_stock_formato,
                    publicacion.getStock(),
                    publicacion.getEstado()));
            verificado.setVisibility(publicacion.isVerificado() ? View.VISIBLE : View.GONE);

            cargarPortada(publicacion);
            editar.setOnClickListener(v -> listener.onEditar(publicacion));
            eliminar.setOnClickListener(v -> listener.onEliminar(publicacion));
        }

        private void cargarPortada(Publicacion publicacion) {
            List<ImagenProducto> imagenes = publicacion.getImagenes();
            String url = imagenes.isEmpty()
                    ? ""
                    : imagenes.get(0).urlPublica(BuildConfig.SUPABASE_URL);
            if (url.isEmpty()) {
                foto.setImageResource(android.R.drawable.ic_menu_gallery);
                return;
            }
            Glide.with(foto.getContext())
                    .load(url)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(foto);
        }
    }
}
