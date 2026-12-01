package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Lista de deseos y cotización estimada del comprador (sin pagos ni pedidos). */
public final class ListaDeseos {
    /** Lista activa abierta para agregar o modificar ítems. */
    public static final String ESTADO_ABIERTA = "Abierta";
    /** Lista exportada o generada como cotización. */
    public static final String ESTADO_COTIZADA = "Cotizada";
    /** Lista vaciada o eliminada. */
    public static final String ESTADO_ELIMINADA = "Eliminada";

    @NonNull
    private final String id;
    @Nullable
    private final String idUsuario;
    @Nullable
    private final String idSesion;
    @NonNull
    private final String estado;
    @NonNull
    private final List<ItemListaDeseos> items;
    @NonNull
    private final BigDecimal totalEstimado;

    /** Crea una lista de deseos inmutable con su total estimado. */
    public ListaDeseos(@NonNull String id, @Nullable String idUsuario, @Nullable String idSesion,
                       @NonNull String estado, @Nullable List<ItemListaDeseos> items,
                       @NonNull BigDecimal totalEstimado) {
        this.id = id == null ? "" : id;
        this.idUsuario = idUsuario;
        this.idSesion = idSesion;
        this.estado = estado == null || estado.isEmpty() ? ESTADO_ABIERTA : estado;
        this.items = items == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(items));
        this.totalEstimado = totalEstimado == null ? BigDecimal.ZERO : totalEstimado;
    }

    /** UUID de public.lista_deseos; vacío cuando es solo local/anónima. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del usuario autenticado; nulo cuando es anónima. */
    @Nullable
    public String getIdUsuario() {
        return idUsuario;
    }

    /** Identificador de sesión local para comprador anónimo. */
    @Nullable
    public String getIdSesion() {
        return idSesion;
    }

    /** Abierta, Cotizada o Eliminada. */
    @NonNull
    public String getEstado() {
        return estado;
    }

    /** Ítems inmutables de la lista. */
    @NonNull
    public List<ItemListaDeseos> getItems() {
        return items;
    }

    /** Total estimado de la cotización en bolivianos. */
    @NonNull
    public BigDecimal getTotalEstimado() {
        return totalEstimado;
    }
}
