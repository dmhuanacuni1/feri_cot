package com.umsa.cotizador.app.ui.catalogo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Negocio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adapter del listado de negocios propios del vendedor. */
public final class NegocioAdapter extends RecyclerView.Adapter<NegocioAdapter.NegocioViewHolder> {
    /** Callback de interacción con cada fila. */
    public interface OnNegocioClickListener {
        /** Abre el catálogo de productos del negocio. */
        void onProductos(Negocio negocio);

        /** Abre el formulario con los datos del negocio. */
        void onEditar(Negocio negocio);

        /** Solicita la eliminación del negocio. */
        void onEliminar(Negocio negocio);
    }

    private final List<Negocio> negocios;
    private final OnNegocioClickListener listener;

    /** Crea el adapter con su lista y su listener. */
    public NegocioAdapter(List<Negocio> negocios, OnNegocioClickListener listener) {
        this.negocios = negocios == null ? new ArrayList<>() : negocios;
        this.listener = listener;
    }

    /** Reemplaza el contenido y refresca la lista. */
    public void submit(List<Negocio> datos) {
        negocios.clear();
        if (datos != null) {
            negocios.addAll(datos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NegocioViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_negocio, padre, false);
        return new NegocioViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull NegocioViewHolder titular, int posicion) {
        titular.bind(negocios.get(posicion), listener);
    }

    @Override
    public int getItemCount() {
        return negocios.size();
    }

    /** ViewHolder de una fila de negocio. */
    static final class NegocioViewHolder extends RecyclerView.ViewHolder {
        private final TextView nombre;
        private final TextView descripcion;
        private final TextView direccion;
        private final TextView estado;
        private final TextView coordenadas;
        private final MaterialButton productos;
        private final MaterialButton editar;
        private final MaterialButton eliminar;

        NegocioViewHolder(View vista) {
            super(vista);
            nombre = vista.findViewById(R.id.tvNombreNegocio);
            descripcion = vista.findViewById(R.id.tvDescripcionNegocio);
            direccion = vista.findViewById(R.id.tvDireccionNegocio);
            estado = vista.findViewById(R.id.tvEstadoNegocio);
            coordenadas = vista.findViewById(R.id.tvCoordenadasNegocio);
            productos = vista.findViewById(R.id.btnProductosNegocio);
            editar = vista.findViewById(R.id.btnEditarNegocio);
            eliminar = vista.findViewById(R.id.btnEliminarNegocio);
        }

        void bind(Negocio negocio, OnNegocioClickListener listener) {
            nombre.setText(negocio.getNombre());
            descripcion.setText(negocio.getDescripcion() == null ? "" : negocio.getDescripcion());
            direccion.setText(negocio.getDireccion() == null ? "" : negocio.getDireccion());
            estado.setText(negocio.getEstado());
            coordenadas.setText(String.format(Locale.US, "%.6f, %.6f",
                    negocio.latitudDouble(), negocio.longitudDouble()));
            productos.setOnClickListener(v -> listener.onProductos(negocio));
            editar.setOnClickListener(v -> listener.onEditar(negocio));
            eliminar.setOnClickListener(v -> listener.onEliminar(negocio));
        }
    }
}
