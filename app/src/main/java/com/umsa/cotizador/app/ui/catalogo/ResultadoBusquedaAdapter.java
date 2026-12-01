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
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.util.Formato;

import java.util.ArrayList;
import java.util.List;

/** Adapter de resultados de búsqueda ordenados por precio (R18–R21). */
public final class ResultadoBusquedaAdapter
        extends RecyclerView.Adapter<ResultadoBusquedaAdapter.ResultadoViewHolder> {
    /** Acciones disponibles sobre cada resultado de búsqueda. */
    public interface OnResultadoClickListener {
        /** Abre la vista de detalle de la publicación seleccionada. */
        void onDetalle(ResultadoBusqueda resultado);

        /** Abre la pantalla de comparación para el producto seleccionado. */
        void onComparar(ResultadoBusqueda resultado);

        /** Abre el mapa con los puestos que ofrecen el producto. */
        void onVerMapa(ResultadoBusqueda resultado);

        /** Agrega la publicación a la Lista de Deseos. */
        void onAgregarDeseo(ResultadoBusqueda resultado);
    }

    private final List<ResultadoBusqueda> resultados;
    private final OnResultadoClickListener listener;
    private final boolean mostrarComparar;

    /** Crea el adapter con su lista inicial y el listener de interacciones. */
    public ResultadoBusquedaAdapter(List<ResultadoBusqueda> resultados,
                                    OnResultadoClickListener listener) {
        this(resultados, listener, true);
    }

    /** Crea el adapter permitiendo ocultar el botón Comparar dentro de la vista comparativa. */
    public ResultadoBusquedaAdapter(List<ResultadoBusqueda> resultados,
                                    OnResultadoClickListener listener,
                                    boolean mostrarComparar) {
        this.resultados = resultados == null ? new ArrayList<>() : resultados;
        this.listener = listener;
        this.mostrarComparar = mostrarComparar;
    }

    /** Reemplaza los resultados visibles y actualiza el listado. */
    public void submit(List<ResultadoBusqueda> datos) {
        resultados.clear();
        if (datos != null) {
            resultados.addAll(datos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ResultadoViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_resultado_busqueda, padre, false);
        return new ResultadoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ResultadoViewHolder titular, int posicion) {
        titular.bind(resultados.get(posicion), listener, mostrarComparar);
    }

    @Override
    public int getItemCount() {
        return resultados.size();
    }

    /** ViewHolder de una publicación encontrada en la búsqueda. */
    static final class ResultadoViewHolder extends RecyclerView.ViewHolder {
        private final ImageView foto;
        private final TextView nombreProducto;
        private final TextView categoria;
        private final TextView precio;
        private final TextView masBarato;
        private final TextView descripcion;
        private final TextView especificaciones;
        private final TextView negocio;
        private final MaterialButton comparar;
        private final MaterialButton mapa;
        private final MaterialButton deseo;

        ResultadoViewHolder(View vista) {
            super(vista);
            foto = vista.findViewById(R.id.ivFotoResultado);
            nombreProducto = vista.findViewById(R.id.tvProductoResultado);
            categoria = vista.findViewById(R.id.tvCategoriaResultado);
            precio = vista.findViewById(R.id.tvPrecioResultado);
            masBarato = vista.findViewById(R.id.tvMasBaratoResultado);
            descripcion = vista.findViewById(R.id.tvDescripcionResultado);
            especificaciones = vista.findViewById(R.id.tvEspecificacionesResultado);
            negocio = vista.findViewById(R.id.tvNegocioResultado);
            comparar = vista.findViewById(R.id.btnCompararResultado);
            mapa = vista.findViewById(R.id.btnMapaResultado);
            deseo = vista.findViewById(R.id.btnDeseoResultado);
        }

        void bind(ResultadoBusqueda item, OnResultadoClickListener listener,
                  boolean mostrarComparar) {
            Publicacion publicacion = item.getPublicacion();
            Producto producto = publicacion.getProducto();
            Negocio puesto = item.getNegocio();

            nombreProducto.setText(producto.getNombre());
            String nomCat = producto.getNombreCategoria();
            categoria.setText(nomCat == null || nomCat.isEmpty()
                    ? itemView.getContext().getString(R.string.catalogo_sin_categoria)
                    : nomCat);
            precio.setText(Formato.dinero(item.getPrecio().doubleValue()));
            masBarato.setVisibility(item.isMasBarata() ? View.VISIBLE : View.GONE);

            String desc = producto.getDescripcion() == null ? "" : producto.getDescripcion().trim();
            descripcion.setVisibility(desc.isEmpty() ? View.GONE : View.VISIBLE);
            descripcion.setText(desc);

            String especs = producto.getEspecificaciones();
            especificaciones.setVisibility(especs.isEmpty() ? View.GONE : View.VISIBLE);
            especificaciones.setText(especs);

            String direccion = puesto.getDireccion() == null ? "" : puesto.getDireccion().trim();
            negocio.setText(direccion.isEmpty()
                    ? puesto.getNombre()
                    : puesto.getNombre() + " · " + direccion);

            cargarPortada(publicacion);
            comparar.setVisibility(mostrarComparar ? View.VISIBLE : View.GONE);
            itemView.setOnClickListener(v -> listener.onDetalle(item));
            comparar.setOnClickListener(v -> listener.onComparar(item));
            mapa.setOnClickListener(v -> listener.onVerMapa(item));
            deseo.setOnClickListener(v -> listener.onAgregarDeseo(item));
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
