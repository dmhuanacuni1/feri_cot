package com.umsa.cotizador.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;

import java.util.List;
import java.util.Locale;

/** Adapter del resultado de búsqueda: una publicación por puesto. */
public final class PublicacionAdapter extends RecyclerView.Adapter<PublicacionAdapter.ViewHolder> {
    public interface Acciones {
        void comparar(Publicacion publicacion);
        void mapa(Publicacion publicacion);
        void deseo(Publicacion publicacion);
        void valorar(Publicacion publicacion);
    }

    private final List<Publicacion> datos;
    private final Acciones acciones;

    public PublicacionAdapter(List<Publicacion> datos, Acciones acciones) {
        this.datos = datos;
        this.acciones = acciones;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_publicacion, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        final Publicacion p = datos.get(position);
        h.producto.setText(p.getNombreProducto());
        h.negocio.setText(p.getNombreNegocio() + " · " + p.getReferencia());
        h.detalle.setText(p.getCategoria() + " · " + p.getDescripcionProducto() + " · stock " + p.getStock());
        h.precio.setText(Formato.dinero(p.getPrecio()));
        h.barato.setVisibility(p.isMasBarata() ? View.VISIBLE : View.GONE);
        if (p.getImagenUrl().isEmpty()) {
            h.imagen.setVisibility(View.GONE);
        } else {
            h.imagen.setVisibility(View.VISIBLE);
            Glide.with(h.imagen.getContext())
                    .load(p.getImagenUrl())
                    .centerCrop()
                    .into(h.imagen);
        }
        if (p.getNumCalificaciones() == 0) {
            h.calificacion.setText("Sin calificaciones todavía");
        } else {
            h.calificacion.setText(String.format(Locale.US, "★ %.1f · %d calificación(es)",
                    p.getPromedioCalificacion(), p.getNumCalificaciones()));
        }
        h.comparar.setOnClickListener(v -> acciones.comparar(p));
        h.mapa.setOnClickListener(v -> acciones.mapa(p));
        h.deseo.setOnClickListener(v -> acciones.deseo(p));
        h.valorar.setOnClickListener(v -> acciones.valorar(p));
    }

    @Override
    public int getItemCount() { return datos.size(); }

    public void actualizar(List<Publicacion> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imagen;
        final TextView producto;
        final TextView negocio;
        final TextView calificacion;
        final TextView detalle;
        final TextView precio;
        final TextView barato;
        final Button comparar;
        final Button mapa;
        final Button deseo;
        final Button valorar;

        ViewHolder(View v) {
            super(v);
            imagen = v.findViewById(R.id.imgProducto);
            producto = v.findViewById(R.id.txtProducto);
            negocio = v.findViewById(R.id.txtNegocio);
            calificacion = v.findViewById(R.id.txtCalificacion);
            detalle = v.findViewById(R.id.txtDetalle);
            precio = v.findViewById(R.id.txtPrecio);
            barato = v.findViewById(R.id.txtBarato);
            comparar = v.findViewById(R.id.btnComparar);
            mapa = v.findViewById(R.id.btnMapa);
            deseo = v.findViewById(R.id.btnDeseo);
            valorar = v.findViewById(R.id.btnValorar);
        }
    }
}
