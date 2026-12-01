package com.umsa.cotizador.app.ui.lista_deseos;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.util.Formato;

import java.util.ArrayList;
import java.util.List;

/** Adapter de ítems de la Lista de Deseos con cantidad, subtotal y eliminación (R26–R29). */
public final class ItemDeseoAdapter
        extends RecyclerView.Adapter<ItemDeseoAdapter.ItemDeseoViewHolder> {
    /** Acciones de edición sobre cada ítem de la lista. */
    public interface OnItemDeseoListener {
        /** Modifica la cantidad del ítem (+1 o -1). */
        void onCambiarCantidad(ItemListaDeseos item, int delta);

        /** Elimina el ítem de la lista de deseos. */
        void onEliminar(ItemListaDeseos item);
    }

    private final List<ItemListaDeseos> items;
    private final OnItemDeseoListener listener;

    /** Crea el adapter con su lista inicial y su listener. */
    public ItemDeseoAdapter(List<ItemListaDeseos> items, OnItemDeseoListener listener) {
        this.items = items == null ? new ArrayList<>() : items;
        this.listener = listener;
    }

    /** Reemplaza los ítems mostrados y refresca el RecyclerView. */
    public void submit(List<ItemListaDeseos> datos) {
        items.clear();
        if (datos != null) {
            items.addAll(datos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ItemDeseoViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_lista_deseo, padre, false);
        return new ItemDeseoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemDeseoViewHolder titular, int posicion) {
        titular.bind(items.get(posicion), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** ViewHolder de una fila de Lista de Deseos. */
    static final class ItemDeseoViewHolder extends RecyclerView.ViewHolder {
        private final TextView producto;
        private final TextView negocio;
        private final TextView precioUnitario;
        private final TextView subtotal;
        private final TextView cantidad;
        private final MaterialButton menos;
        private final MaterialButton mas;
        private final MaterialButton eliminar;

        ItemDeseoViewHolder(View vista) {
            super(vista);
            producto = vista.findViewById(R.id.tvItemProductoDeseo);
            negocio = vista.findViewById(R.id.tvItemNegocioDeseo);
            precioUnitario = vista.findViewById(R.id.tvItemPrecioUnitario);
            subtotal = vista.findViewById(R.id.tvItemSubtotalDeseo);
            cantidad = vista.findViewById(R.id.tvItemCantidadDeseo);
            menos = vista.findViewById(R.id.btnMenosDeseo);
            mas = vista.findViewById(R.id.btnMasDeseo);
            eliminar = vista.findViewById(R.id.btnEliminarItemDeseo);
        }

        void bind(ItemListaDeseos item, OnItemDeseoListener listener) {
            producto.setText(item.getNombreProducto());
            negocio.setText(item.getNombreNegocio());
            precioUnitario.setText(Formato.dinero(item.getPrecioUnitario().doubleValue()));
            subtotal.setText(itemView.getContext().getString(
                    R.string.deseos_subtotal_formato,
                    Formato.dinero(item.getSubtotal().doubleValue())));
            cantidad.setText(String.valueOf(item.getCantidad()));
            menos.setOnClickListener(v -> listener.onCambiarCantidad(item, -1));
            mas.setOnClickListener(v -> listener.onCambiarCantidad(item, 1));
            eliminar.setOnClickListener(v -> listener.onEliminar(item));
        }
    }
}
