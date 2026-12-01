package com.umsa.cotizador.app.ui.resenas;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Comentario;

import java.util.ArrayList;
import java.util.List;

/** Adapter para listar comentarios de compradores sobre un producto (Módulo 11). */
public final class ComentarioAdapter
        extends RecyclerView.Adapter<ComentarioAdapter.ComentarioViewHolder> {
    /** Listener de eliminación para comentarios propios. */
    public interface OnEliminarClickListener {
        /** Solicita eliminar el comentario seleccionado. */
        void onEliminar(Comentario comentario);
    }

    private final List<Comentario> comentarios = new ArrayList<>();
    private final OnEliminarClickListener listener;
    private String idUsuarioActual = "";

    /** Crea el adapter con su callback de eliminación. */
    public ComentarioAdapter(@NonNull OnEliminarClickListener listener) {
        this.listener = listener;
    }

    /** Actualiza el listado de comentarios y el usuario propietario habilitado para borrar. */
    public void submit(@Nullable List<Comentario> datos, @Nullable String idUsuario) {
        this.idUsuarioActual = idUsuario == null ? "" : idUsuario;
        comentarios.clear();
        if (datos != null) {
            comentarios.addAll(datos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ComentarioViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_comentario, padre, false);
        return new ComentarioViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ComentarioViewHolder titular, int posicion) {
        titular.bind(comentarios.get(posicion), idUsuarioActual, listener);
    }

    @Override
    public int getItemCount() {
        return comentarios.size();
    }

    /** ViewHolder de una tarjeta de comentario. */
    static final class ComentarioViewHolder extends RecyclerView.ViewHolder {
        private final TextView meta;
        private final TextView texto;
        private final MaterialButton eliminar;

        ComentarioViewHolder(View vista) {
            super(vista);
            meta = vista.findViewById(R.id.tvComentarioMeta);
            texto = vista.findViewById(R.id.tvComentarioTexto);
            eliminar = vista.findViewById(R.id.btnEliminarComentario);
        }

        void bind(Comentario item, String idUsuarioActual, OnEliminarClickListener listener) {
            String fecha = item.getCreadoEn().isEmpty() ? "" : " · " + item.getCreadoEn();
            meta.setText(item.getTipo() + fecha);
            texto.setText(item.getTexto());
            boolean esPropio = !idUsuarioActual.isEmpty()
                    && idUsuarioActual.equals(item.getIdUsuario());
            eliminar.setVisibility(esPropio ? View.VISIBLE : View.GONE);
            eliminar.setOnClickListener(esPropio ? v -> listener.onEliminar(item) : null);
        }
    }
}
