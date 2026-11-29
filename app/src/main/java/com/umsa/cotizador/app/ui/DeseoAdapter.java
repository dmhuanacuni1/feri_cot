package com.umsa.cotizador.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.util.Formato;

import java.util.List;

/** Adapter de la lista de deseos con cantidades y subtotal por ítem. */
public final class DeseoAdapter extends RecyclerView.Adapter<DeseoAdapter.ViewHolder> {
    public interface Acciones {
        void cambiarCantidad(String idPublicacion, int delta);
        void eliminar(String idPublicacion);
    }

    private final List<ItemDeseo> datos;
    private final Acciones acciones;

    public DeseoAdapter(List<ItemDeseo> datos, Acciones acciones) {
        this.datos = datos;
        this.acciones = acciones;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_deseo, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        final ItemDeseo item = datos.get(position);
        h.producto.setText(item.getNombreProducto());
        h.negocio.setText(item.getNombreNegocio());
        h.cantidad.setText(String.valueOf(item.getCantidad()));
        h.precio.setText(Formato.dinero(item.getSubtotal()));
        h.menos.setOnClickListener(v -> acciones.cambiarCantidad(item.getIdPublicacion(), -1));
        h.mas.setOnClickListener(v -> acciones.cambiarCantidad(item.getIdPublicacion(), 1));
        h.eliminar.setOnClickListener(v -> acciones.eliminar(item.getIdPublicacion()));
    }

    @Override
    public int getItemCount() { return datos.size(); }

    public void actualizar(List<ItemDeseo> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView producto;
        final TextView negocio;
        final TextView cantidad;
        final TextView precio;
        final Button menos;
        final Button mas;
        final Button eliminar;

        ViewHolder(View v) {
            super(v);
            producto = v.findViewById(R.id.txtProductoDeseo);
            negocio = v.findViewById(R.id.txtNegocioDeseo);
            cantidad = v.findViewById(R.id.txtCantidad);
            precio = v.findViewById(R.id.txtPrecioDeseo);
            menos = v.findViewById(R.id.btnMenos);
            mas = v.findViewById(R.id.btnMas);
            eliminar = v.findViewById(R.id.btnEliminar);
        }
    }
}
