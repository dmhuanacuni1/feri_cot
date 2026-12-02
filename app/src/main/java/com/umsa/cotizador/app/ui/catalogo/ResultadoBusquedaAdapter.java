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
        private final TextView precio;
        private final TextView masBarato;
        private final TextView negocio;
        private final MaterialButton comparar;
        private final MaterialButton mapa;
        private final MaterialButton deseo;

        ResultadoViewHolder(View vista) {
            super(vista);
            foto = vista.findViewById(R.id.ivFotoResultado);
            nombreProducto = vista.findViewById(R.id.tvProductoResultado);
            precio = vista.findViewById(R.id.tvPrecioResultado);
            masBarato = vista.findViewById(R.id.tvMasBaratoResultado);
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
            precio.setText(Formato.dinero(item.getPrecio().doubleValue()));
            masBarato.setVisibility(item.isMasBarata() ? View.VISIBLE : View.GONE);

            StringBuilder meta = new StringBuilder();
            String dir = puesto.getDireccion() == null ? "" : puesto.getDireccion().trim();
            if (!dir.isEmpty()) {
                meta.append(dir).append(" — ");
            }
            meta.append(puesto.getNombre());
            String nomCat = producto.getNombreCategoria();
            if (nomCat != null && !nomCat.isEmpty()) {
                meta.append(" · ").append(nomCat);
            }
            meta.append(" · stock ").append(publicacion.getStock());
            negocio.setText(meta.toString());

            cargarPortada(publicacion);
            comparar.setVisibility(mostrarComparar ? View.VISIBLE : View.GONE);
            itemView.setOnClickListener(v -> listener.onDetalle(item));
            comparar.setOnClickListener(v -> listener.onComparar(item));
            mapa.setOnClickListener(v -> listener.onVerMapa(item));
            deseo.setOnClickListener(v -> listener.onAgregarDeseo(item));
        }

        private void cargarPortada(Publicacion publicacion) {
            List<ImagenProducto> imagenes = publicacion.getImagenes();
            if (imagenes.isEmpty() || BuildConfig.SUPABASE_URL.isEmpty()) {
                foto.setVisibility(View.GONE);
                return;
            }
            foto.setVisibility(View.VISIBLE);
            String url = imagenes.get(0).urlPublica(BuildConfig.SUPABASE_URL);
            Glide.with(foto.getContext()).load(url).into(foto);
        }
    }
}
