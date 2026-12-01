package com.umsa.cotizador.app.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;

import java.util.ArrayList;
import java.util.List;

/** Adapter reutilizable para las cuatro secciones del panel administrativo. */
public final class AdminItemAdapter
        extends RecyclerView.Adapter<AdminItemAdapter.AdminViewHolder> {
    private final List<FilaAdmin> filas = new ArrayList<>();

    /** Reemplaza la lista visible de tarjetas administrativas. */
    public void submit(@Nullable List<FilaAdmin> nuevas) {
        filas.clear();
        if (nuevas != null) {
            filas.addAll(nuevas);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_admin, padre, false);
        return new AdminViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminViewHolder titular, int posicion) {
        titular.bind(filas.get(posicion));
    }

    @Override
    public int getItemCount() {
        return filas.size();
    }

    /** Modelo visual de una tarjeta administrativa con hasta dos acciones rápidas. */
    public static final class FilaAdmin {
        private final String titulo;
        private final String detalle;
        private final String estado;
        private final String textoAccion1;
        private final Runnable accion1;
        private final String textoAccion2;
        private final Runnable accion2;

        /** Crea una fila administrativa con sus textos y acciones opcionales. */
        public FilaAdmin(@NonNull String titulo, @NonNull String detalle, @NonNull String estado,
                         @Nullable String textoAccion1, @Nullable Runnable accion1,
                         @Nullable String textoAccion2, @Nullable Runnable accion2) {
            this.titulo = titulo;
            this.detalle = detalle;
            this.estado = estado;
            this.textoAccion1 = textoAccion1;
            this.accion1 = accion1;
            this.textoAccion2 = textoAccion2;
            this.accion2 = accion2;
        }
    }

    /** ViewHolder de cada tarjeta del panel administrativo. */
    static final class AdminViewHolder extends RecyclerView.ViewHolder {
        private final TextView titulo;
        private final TextView detalle;
        private final TextView estado;
        private final MaterialButton accion1;
        private final MaterialButton accion2;

        AdminViewHolder(View vista) {
            super(vista);
            titulo = vista.findViewById(R.id.tvAdminTitulo);
            detalle = vista.findViewById(R.id.tvAdminDetalle);
            estado = vista.findViewById(R.id.tvAdminEstado);
            accion1 = vista.findViewById(R.id.btnAdminAccion1);
            accion2 = vista.findViewById(R.id.btnAdminAccion2);
        }

        void bind(FilaAdmin fila) {
            titulo.setText(fila.titulo);
            detalle.setText(fila.detalle);
            estado.setText(fila.estado);
            configurarBoton(accion1, fila.textoAccion1, fila.accion1);
            configurarBoton(accion2, fila.textoAccion2, fila.accion2);
        }

        private void configurarBoton(MaterialButton boton, @Nullable String texto,
                                     @Nullable Runnable accion) {
            if (texto == null || texto.isEmpty() || accion == null) {
                boton.setVisibility(View.GONE);
                boton.setOnClickListener(null);
                return;
            }
            boton.setVisibility(View.VISIBLE);
            boton.setText(texto);
            boton.setOnClickListener(v -> accion.run());
        }
    }
}
